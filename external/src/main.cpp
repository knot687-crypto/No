#include <windows.h>
#include <d3d11.h>
#include <dwmapi.h>
#include <algorithm>
#include <chrono>
#include <cmath>
#include <cstdio>
#include <string>

#include <imgui.h>
#include <imgui_impl_dx11.h>
#include <imgui_impl_win32.h>

#include "config.hpp"
#include "roblox.hpp"
#include "triggerbot.hpp"
#include "ui.hpp"

extern IMGUI_IMPL_API LRESULT ImGui_ImplWin32_WndProcHandler(HWND, UINT, WPARAM, LPARAM);

namespace {
	ID3D11Device* device = nullptr;
	ID3D11DeviceContext* context = nullptr;
	IDXGISwapChain* swapChain = nullptr;
	ID3D11RenderTargetView* renderTarget = nullptr;
	UINT pendingWidth = 0, pendingHeight = 0;

	void createRenderTarget() {
		ID3D11Texture2D* backBuffer = nullptr;
		swapChain->GetBuffer(0, IID_PPV_ARGS(&backBuffer));
		device->CreateRenderTargetView(backBuffer, nullptr, &renderTarget);
		backBuffer->Release();
	}

	void releaseRenderTarget() {
		if (renderTarget) {
			renderTarget->Release();
			renderTarget = nullptr;
		}
	}

	bool createDevice(HWND hwnd) {
		DXGI_SWAP_CHAIN_DESC desc{};
		desc.BufferCount = 2;
		desc.BufferDesc.Format = DXGI_FORMAT_R8G8B8A8_UNORM;
		desc.BufferDesc.RefreshRate = { 0, 1 };
		desc.Flags = DXGI_SWAP_CHAIN_FLAG_ALLOW_MODE_SWITCH;
		desc.BufferUsage = DXGI_USAGE_RENDER_TARGET_OUTPUT;
		desc.OutputWindow = hwnd;
		desc.SampleDesc.Count = 1;
		desc.Windowed = TRUE;
		desc.SwapEffect = DXGI_SWAP_EFFECT_DISCARD;

		const D3D_FEATURE_LEVEL levels[] = { D3D_FEATURE_LEVEL_11_0, D3D_FEATURE_LEVEL_10_0 };
		D3D_FEATURE_LEVEL level;
		HRESULT result = D3D11CreateDeviceAndSwapChain(nullptr, D3D_DRIVER_TYPE_HARDWARE, nullptr, 0, levels, 2,
			D3D11_SDK_VERSION, &desc, &swapChain, &device, &level, &context);
		if (result == DXGI_ERROR_UNSUPPORTED)
			result = D3D11CreateDeviceAndSwapChain(nullptr, D3D_DRIVER_TYPE_WARP, nullptr, 0, levels, 2,
				D3D11_SDK_VERSION, &desc, &swapChain, &device, &level, &context);
		if (FAILED(result))
			return false;

		createRenderTarget();
		return true;
	}

	void destroyDevice() {
		releaseRenderTarget();
		if (swapChain) swapChain->Release();
		if (context) context->Release();
		if (device) device->Release();
	}

	LRESULT CALLBACK windowProc(HWND hwnd, UINT message, WPARAM wParam, LPARAM lParam) {
		if (ImGui_ImplWin32_WndProcHandler(hwnd, message, wParam, lParam))
			return TRUE;

		switch (message) {
		case WM_SIZE:
			if (wParam != SIZE_MINIMIZED) {
				pendingWidth = LOWORD(lParam);
				pendingHeight = HIWORD(lParam);
			}
			return 0;
		case WM_SYSCOMMAND:
			if ((wParam & 0xfff0) == SC_KEYMENU)
				return 0;
			break;
		case WM_DESTROY:
			PostQuitMessage(0);
			return 0;
		}
		return DefWindowProcW(hwnd, message, wParam, lParam);
	}

	void setClickThrough(HWND hwnd, bool clickThrough) {
		LONG_PTR style = GetWindowLongPtrW(hwnd, GWL_EXSTYLE);
		LONG_PTR next = clickThrough ? (style | WS_EX_TRANSPARENT) : (style & ~WS_EX_TRANSPARENT);
		if (next != style)
			SetWindowLongPtrW(hwnd, GWL_EXSTYLE, next);
	}

	// Keeps the overlay glued to Roblox's client area (or the primary monitor while waiting).
	RECT trackTarget(HWND overlay, HWND roblox) {
		RECT target{};
		POINT origin{};
		if (roblox && !IsIconic(roblox) && GetClientRect(roblox, &target) && ClientToScreen(roblox, &origin)) {
			OffsetRect(&target, origin.x, origin.y);
		}
		else {
			target = { 0, 0, GetSystemMetrics(SM_CXSCREEN), GetSystemMetrics(SM_CYSCREEN) };
		}

		RECT current{};
		GetWindowRect(overlay, &current);
		if (!EqualRect(&current, &target))
			SetWindowPos(overlay, HWND_TOPMOST, target.left, target.top, target.right - target.left, target.bottom - target.top,
				SWP_NOACTIVATE);
		return target;
	}

	void drawHitboxes(Roblox& roblox, const Snapshot& snap, uintptr_t hitPrimitive, float width, float height) {
		ViewMatrix matrix;
		if (!roblox.readViewMatrix(snap, matrix))
			return;

		ImDrawList* draw = ImGui::GetBackgroundDrawList();
		static const int edges[12][2] = { { 0, 1 }, { 1, 3 }, { 3, 2 }, { 2, 0 }, { 4, 5 }, { 5, 7 }, { 7, 6 }, { 6, 4 }, { 0, 4 }, { 1, 5 }, { 2, 6 }, { 3, 7 } };

		for (const Target& target : snap.enemies) {
			if (roblox.readHealth(snap.offsets, target.humanoid) <= 0.f)
				continue;

			for (const PartRef& part : target.parts) {
				PartState state;
				if (!roblox.readPart(snap.offsets, part.primitive, state))
					continue;

				ImVec2 points[8];
				bool visible = true;
				Vec3 half = state.size * 0.5f;
				for (int i = 0; i < 8 && visible; i++) {
					Vec3 local{ (i & 1) ? half.x : -half.x, (i & 2) ? half.y : -half.y, (i & 4) ? half.z : -half.z };
					Vec3 world = state.position + state.rotation.transform(local);
					visible = matrix.project(world, width, height, points[i].x, points[i].y);
				}
				if (!visible)
					continue;

				ImU32 col = part.primitive == hitPrimitive ? IM_COL32(255, 255, 255, 235)
					: target.teammate ? IM_COL32(120, 160, 255, 70) : IM_COL32(255, 255, 255, 60);
				float thickness = part.primitive == hitPrimitive ? 1.6f : 1.f;
				for (const auto& edge : edges)
					draw->AddLine(points[edge[0]], points[edge[1]], col, thickness);
			}
		}
	}

	void statusDot(ImDrawList* draw, ImVec2 center, ImU32 col, float s) {
		float pulse = 0.5f + 0.5f * std::sin(static_cast<float>(ImGui::GetTime()) * 2.4f);
		draw->AddCircleFilled(center, (3.f + 3.f * pulse) * s, (col & ~IM_COL32_A_MASK) | IM_COL32(0, 0, 0, static_cast<int>(50 * (1 - pulse))), 24);
		draw->AddCircleFilled(center, 3.f * s, col, 24);
	}
}

int WINAPI wWinMain(HINSTANCE instance, HINSTANCE, PWSTR, int) {
	SetProcessDpiAwarenessContext(DPI_AWARENESS_CONTEXT_PER_MONITOR_AWARE_V2);
	float dpiScale = static_cast<float>(GetDpiForSystem()) / 96.f;

	Settings settings;
	loadSettings(settings);

	WNDCLASSEXW windowClass{ sizeof(windowClass), CS_CLASSDC, windowProc, 0, 0, instance, nullptr, nullptr, nullptr, nullptr, L"OnyxOverlay", nullptr };
	RegisterClassExW(&windowClass);
	HWND overlay = CreateWindowExW(WS_EX_TOPMOST | WS_EX_LAYERED | WS_EX_TRANSPARENT | WS_EX_TOOLWINDOW, windowClass.lpszClassName, L"Onyx",
		WS_POPUP, 0, 0, GetSystemMetrics(SM_CXSCREEN), GetSystemMetrics(SM_CYSCREEN), nullptr, nullptr, instance, nullptr);
	SetLayeredWindowAttributes(overlay, 0, 255, LWA_ALPHA);
	MARGINS margins{ -1, -1, -1, -1 };
	DwmExtendFrameIntoClientArea(overlay, &margins);

	if (!createDevice(overlay)) {
		destroyDevice();
		UnregisterClassW(windowClass.lpszClassName, instance);
		MessageBoxW(nullptr, L"Direct3D 11 could not be initialised.", L"Onyx", MB_ICONERROR);
		return 1;
	}

	ShowWindow(overlay, SW_SHOWDEFAULT);
	UpdateWindow(overlay);

	IMGUI_CHECKVERSION();
	ImGui::CreateContext();
	ImGui::GetIO().IniFilename = nullptr;
	ui::setup(dpiScale);
	ImGui_ImplWin32_Init(overlay);
	ImGui_ImplDX11_Init(device, context);

	Roblox roblox;
	Triggerbot trigger(roblox);
	trigger.start(settings);

	bool menuOpen = true;
	bool menuKeyWasDown = false;
	bool quit = false;
	bool menuPlaced = false;
	ImVec2 menuPos;
	int tab = 0;
	auto saveDue = std::chrono::steady_clock::time_point::max();

	const char* activationItems[] = { "Always", "Hold", "Toggle" };
	const char* aimItems[] = { "Cursor", "Center" };
	const char* fireItems[] = { "Tap", "Hold" };
	const char* hitboxItems[] = { "Head", "Torso", "Arms", "Legs" };
	const char* tabItems[] = { "Trigger", "Settings" };

	while (!quit) {
		MSG message;
		while (PeekMessageW(&message, nullptr, 0, 0, PM_REMOVE)) {
			TranslateMessage(&message);
			DispatchMessageW(&message);
			if (message.message == WM_QUIT)
				quit = true;
		}
		if (quit)
			break;

		if (pendingWidth) {
			releaseRenderTarget();
			swapChain->ResizeBuffers(0, pendingWidth, pendingHeight, DXGI_FORMAT_UNKNOWN, 0);
			pendingWidth = pendingHeight = 0;
			createRenderTarget();
		}

		HWND robloxWindow = roblox.window();
		RECT area = trackTarget(overlay, robloxWindow);
		float areaWidth = static_cast<float>(area.right - area.left);
		float areaHeight = static_cast<float>(area.bottom - area.top);

		bool menuKeyDown = settings.menuKey && (GetAsyncKeyState(settings.menuKey) & 0x8000);
		if (menuKeyDown && !menuKeyWasDown) {
			menuOpen = !menuOpen;
			if (menuOpen)
				SetForegroundWindow(overlay);
			else if (robloxWindow)
				SetForegroundWindow(robloxWindow);
		}
		menuKeyWasDown = menuKeyDown;
		setClickThrough(overlay, !menuOpen);

		ImGui_ImplDX11_NewFrame();
		ImGui_ImplWin32_NewFrame();
		ImGui::NewFrame();

		float s = ui::scale();
		TriggerStatus status = trigger.status();
		HWND foreground = GetForegroundWindow();
		bool robloxVisible = robloxWindow && (foreground == robloxWindow || foreground == overlay);

		if (robloxVisible && (settings.drawHitboxes || settings.drawAimPoint)) {
			auto snap = roblox.snapshot();
			if (settings.drawHitboxes && snap->valid)
				drawHitboxes(roblox, *snap, trigger.hitPrimitive(), areaWidth, areaHeight);

			if (settings.drawAimPoint) {
				ImVec2 point(areaWidth * 0.5f, areaHeight * 0.5f);
				POINT cursor{};
				if (settings.aimPoint == static_cast<int>(AimPoint::Cursor) && GetCursorPos(&cursor) && ScreenToClient(robloxWindow, &cursor))
					point = ImVec2(static_cast<float>(cursor.x), static_cast<float>(cursor.y));
				ImU32 col = status.onTarget ? IM_COL32(255, 255, 255, 255) : IM_COL32(255, 255, 255, 120);
				ImGui::GetBackgroundDrawList()->AddCircle(point, 4.f * s, col, 24, 1.5f);
			}
		}

		// Fade and lift on open/close; the window stays draggable at rest.
		float shown = ui::animate(ImGui::GetID("##menu"), menuOpen ? 1.f : 0.f, 14.f);
		if (shown > 0.003f) {
			ImVec2 size(700 * s, 0);
			if (!menuPlaced) {
				menuPos = ImVec2((areaWidth - size.x) * 0.5f, areaHeight * 0.5f - 250 * s);
				menuPlaced = true;
			}
			menuPos.x = std::clamp(menuPos.x, 0.f, std::max(0.f, areaWidth - size.x));
			menuPos.y = std::clamp(menuPos.y, 0.f, std::max(0.f, areaHeight - 120 * s));

			// Only pin the position while animating, so ImGui can drag the window at rest.
			float lift = (1.f - shown) * 10.f * s;
			if (shown < 0.999f || !menuOpen)
				ImGui::SetNextWindowPos(ImVec2(menuPos.x, menuPos.y + lift));
			ImGui::SetNextWindowSize(size);
			ImGui::PushStyleVar(ImGuiStyleVar_Alpha, shown);

			ImGuiWindowFlags flags = ImGuiWindowFlags_NoTitleBar | ImGuiWindowFlags_NoResize | ImGuiWindowFlags_NoCollapse
				| ImGuiWindowFlags_NoScrollbar | ImGuiWindowFlags_NoSavedSettings;
			if (!menuOpen)
				flags |= ImGuiWindowFlags_NoInputs;

			ImGui::Begin("Onyx", nullptr, flags);
			ImDrawList* draw = ImGui::GetWindowDrawList();
			ImVec2 windowPos = ImGui::GetWindowPos();
			ImVec2 windowSize = ImGui::GetWindowSize();

			// Soft shadow behind the window.
			ImDrawList* background = ImGui::GetBackgroundDrawList();
			for (int i = 1; i <= 6; i++) {
				float spread = i * 4.f * s;
				background->AddRectFilled(ImVec2(windowPos.x - spread, windowPos.y - spread + 6 * s),
					ImVec2(windowPos.x + windowSize.x + spread, windowPos.y + windowSize.y + spread + 6 * s),
					IM_COL32(0, 0, 0, static_cast<int>(22 * shown / i)), 14 * s + spread);
			}

			// Header: wordmark, live state, tabs.
			ImGui::PushFont(ui::fonts().title);
			ImGui::TextUnformatted("onyx");
			ImGui::PopFont();
			ImGui::SameLine(0, 10 * s);

			const char* stateText = !status.attached ? "waiting for Roblox" : !status.inGame ? "loading game" : status.firing ? "firing" : status.onTarget ? "on target" : status.armed ? "armed" : "idle";
			ImU32 stateColor = !status.attached ? ui::color::faint : !status.inGame ? ui::color::warn : (status.armed ? ui::color::good : ui::color::muted);
			ImVec2 cursor = ImGui::GetCursorScreenPos();
			statusDot(draw, ImVec2(cursor.x + 4 * s, cursor.y + ImGui::GetFontSize() * 0.5f + 2 * s), stateColor, s);
			ImGui::SetCursorScreenPos(ImVec2(cursor.x + 14 * s, cursor.y + 2 * s));
			ImGui::PushStyleColor(ImGuiCol_Text, ImGui::ColorConvertU32ToFloat4(ui::color::muted));
			ImGui::TextUnformatted(stateText);
			ImGui::PopStyleColor();

			float tabsWidth = ImGui::CalcTextSize("Trigger").x + ImGui::CalcTextSize("Settings").x + 18 * s;
			ImGui::SameLine();
			ImGui::SetCursorPosX(ImGui::GetCursorPosX() + ImGui::GetContentRegionAvail().x - tabsWidth);
			ImGui::SetCursorPosY(ImGui::GetCursorPosY() - 1 * s);
			ui::tabs(&tab, tabItems, 2);

			ImGui::Dummy(ImVec2(0, 10 * s));

			bool changed = false;
			float column = (ImGui::GetContentRegionAvail().x - 12 * s) * 0.5f;

			if (tab == 0) {
				ImGui::BeginGroup();
				ui::beginCard("ACTIVATION", column);
				changed |= ui::toggle("Enabled", &settings.enabled);
				changed |= ui::segmented("Mode", &settings.activation, activationItems, 3);
				changed |= ui::keybind("Key", &settings.triggerKey);
				ui::endCard();
				ImGui::Dummy(ImVec2(0, 8 * s));
				ui::beginCard("TIMING", column);
				changed |= ui::segmented("Fire", &settings.fireMode, fireItems, 2);
				changed |= ui::sliderInt("Reaction delay", &settings.reactionMs, 0, 250, "%d ms");
				changed |= ui::sliderInt(settings.fireMode == static_cast<int>(FireMode::Tap) ? "Click length###hold" : "Minimum hold###hold", &settings.holdMs, 5, 200, "%d ms");
				changed |= ui::sliderInt("Cooldown", &settings.cooldownMs, 0, 500, "%d ms");
				ui::endCard();
				ImGui::Dummy(ImVec2(0, 8 * s));
				ui::beginCard("WALLS", column);
				changed |= ui::toggle("Wall check", &settings.wallCheck);
				if (settings.wallCheck) {
					changed |= ui::toggle("Shoot through invisible parts", &settings.wallIgnoreInvisible);
					changed |= ui::toggle("Shoot through non-collidable parts", &settings.wallIgnoreNonCollidable);
				}
				ui::endCard();
				ImGui::EndGroup();

				ImGui::SameLine(0, 12 * s);

				ImGui::BeginGroup();
				ui::beginCard("TARGETING", column);
				changed |= ui::chips("Hitboxes", &settings.hitboxes, hitboxItems, 4);
				changed |= ui::segmented("Aim point", &settings.aimPoint, aimItems, 2);
				changed |= ui::toggle("Team check", &settings.teamCheck);
				changed |= ui::sliderFloat("Hitbox scale", &settings.hitboxScale, 0.5f, 1.f, "%.2fx");
				changed |= ui::sliderFloat("Max distance", &settings.maxDistance, 25.f, 2000.f, "%.0f studs");
				ui::endCard();
				ImGui::Dummy(ImVec2(0, 8 * s));
				ui::beginCard("OVERLAY", column);
				changed |= ui::toggle("Show hitboxes", &settings.drawHitboxes);
				changed |= ui::toggle("Show aim point", &settings.drawAimPoint);
				ui::endCard();
				ImGui::EndGroup();
			}
			else {
				ImGui::BeginGroup();
				ui::beginCard("GENERAL", column);
				changed |= ui::keybind("Menu key", &settings.menuKey);
				changed |= ui::toggle("Only when Roblox is focused", &settings.requireFocus);
				ImGui::Dummy(ImVec2(0, 6 * s));
				if (ui::button("Save config", (column - 44 * s) * 0.5f))
					saveSettings(settings);
				ImGui::SameLine(0, 12 * s);
				if (ui::button("Unload", (column - 44 * s) * 0.5f))
					quit = true;
				ui::endCard();
				ImGui::EndGroup();

				ImGui::SameLine(0, 12 * s);

				ImGui::BeginGroup();
				ui::beginCard("OFFSETS", column);
				ui::infoRow("Source", status.offsetSource.c_str(), status.offsetSource == "remote" ? ui::color::good : ui::color::muted);
				ui::infoRow("Dump", status.offsetVersion.c_str());
				bool versionKnown = !status.processVersion.empty();
				bool versionMatch = versionKnown && status.processVersion == status.offsetVersion;
				ui::infoRow("Client", versionKnown ? status.processVersion.c_str() : "not running",
					!versionKnown ? ui::color::faint : versionMatch ? ui::color::good : ui::color::bad);
				ui::infoRow("URL", settings.offsetUrls.empty() ? "none" : settings.offsetUrls.front().c_str());
				ui::infoRow("Parts", !status.inGame ? "not in a game" : status.layoutKnown ? "verified" : "not found",
					!status.inGame ? ui::color::faint : status.layoutKnown ? ui::color::good : ui::color::bad);
				if (ImGui::IsItemHovered() && !status.layoutDetail.empty())
					ImGui::SetTooltip("%s", status.layoutDetail.c_str());
				ImGui::Dummy(ImVec2(0, 6 * s));
				if (ui::button("Reload offsets", column - 32 * s))
					trigger.reloadOffsets();
				if (ImGui::IsItemHovered() && !status.offsetDetail.empty())
					ImGui::SetTooltip("%s", status.offsetDetail.c_str());
				ImGui::Dummy(ImVec2(0, 4 * s));
				if (ui::button("Copy debug info", column - 32 * s))
					ImGui::SetClipboardText(trigger.debugReport().c_str());
				ui::endCard();
				ImGui::EndGroup();
			}

			// Footer: live scan numbers.
			ImGui::Dummy(ImVec2(0, 10 * s));
			ImGui::PushFont(ui::fonts().small);
			ImGui::PushStyleColor(ImGuiCol_Text, ImGui::ColorConvertU32ToFloat4(ui::color::faint));
			char footer[256];
			char parts[48] = "";
			if (status.worldParts >= 0)
				snprintf(parts, sizeof(parts), "  ·  %d PARTS", status.worldParts);
			if (status.inGame)
				snprintf(footer, sizeof(footer), "%d PLAYERS%s  ·  SCAN %.0f µs  ·  %.0f HZ%s%s%s", status.players, parts, status.scanMicros, status.scanRate,
					status.target.empty() ? "" : "  ·  ", status.target.c_str(), status.behindWall ? " (COVER)" : "");
			else
				snprintf(footer, sizeof(footer), "%s", status.attached ? "WAITING FOR A GAME" : "OPEN ROBLOX TO ATTACH");
			ImGui::TextUnformatted(footer);
			const char* hint = "INSERT TO HIDE";
			if (settings.menuKey != VK_INSERT)
				hint = "MENU KEY TO HIDE";
			ImGui::SameLine();
			ImGui::SetCursorPosX(ImGui::GetCursorPosX() + ImGui::GetContentRegionAvail().x - ImGui::CalcTextSize(hint).x);
			ImGui::TextUnformatted(hint);
			ImGui::PopStyleColor();
			ImGui::PopFont();

			if (menuOpen && shown >= 0.999f)
				menuPos = ImGui::GetWindowPos();

			ImGui::End();
			ImGui::PopStyleVar();

			if (changed) {
				trigger.updateSettings(settings);
				saveDue = std::chrono::steady_clock::now() + std::chrono::milliseconds(600);
			}
		}

		if (std::chrono::steady_clock::now() >= saveDue) {
			saveSettings(settings);
			saveDue = std::chrono::steady_clock::time_point::max();
		}

		ImGui::Render();
		const float clear[4] = { 0, 0, 0, 0 };
		context->OMSetRenderTargets(1, &renderTarget, nullptr);
		context->ClearRenderTargetView(renderTarget, clear);
		ImGui_ImplDX11_RenderDrawData(ImGui::GetDrawData());
		swapChain->Present(1, 0);
	}

	trigger.stop();
	saveSettings(settings);

	ImGui_ImplDX11_Shutdown();
	ImGui_ImplWin32_Shutdown();
	ImGui::DestroyContext();
	destroyDevice();
	DestroyWindow(overlay);
	UnregisterClassW(windowClass.lpszClassName, instance);
	return 0;
}

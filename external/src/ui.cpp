#define IMGUI_DEFINE_MATH_OPERATORS
#include "ui.hpp"
#include <imgui_internal.h>
#include <windows.h>
#include <algorithm>
#include <cmath>
#include <cstdio>

namespace ui {
	namespace {
		float uiScale = 1.f;
		Fonts loadedFonts;
		ImGuiID capturingKey = 0;

		bool fileExists(const char* path) {
			DWORD attributes = GetFileAttributesA(path);
			return attributes != INVALID_FILE_ATTRIBUTES && !(attributes & FILE_ATTRIBUTE_DIRECTORY);
		}

		ImFont* addFont(const char* path, float size) {
			ImGuiIO& io = ImGui::GetIO();
			ImFontConfig config;
			config.OversampleH = 3;
			config.OversampleV = 2;
			config.PixelSnapH = true;
			if (fileExists(path))
				return io.Fonts->AddFontFromFileTTF(path, size, &config);
			config.SizePixels = size;
			return io.Fonts->AddFontDefault(&config);
		}

		ImGuiID subId(ImGuiID id, const char* suffix) {
			return ImHashStr(suffix, 0, id);
		}

		// Shared row scaffold: reserves the full content width and runs button behaviour on it.
		struct Row {
			ImRect bb;
			ImGuiID id = 0;
			bool hovered = false;
			bool held = false;
			bool pressed = false;
			bool visible = false;
		};

		Row row(const char* label, float height, ImGuiButtonFlags flags = 0) {
			Row r;
			ImGuiWindow* window = ImGui::GetCurrentWindow();
			if (window->SkipItems)
				return r;

			r.id = window->GetID(label);
			ImVec2 pos = window->DC.CursorPos;
			r.bb = ImRect(pos, pos + ImVec2(ImGui::GetContentRegionAvail().x, height));
			ImGui::ItemSize(r.bb);
			if (!ImGui::ItemAdd(r.bb, r.id))
				return r;

			r.visible = true;
			r.pressed = ImGui::ButtonBehavior(r.bb, r.id, &r.hovered, &r.held, flags);
			return r;
		}

		void labelText(const Row& r, const char* label, ImU32 col) {
			ImDrawList* draw = ImGui::GetWindowDrawList();
			float y = r.bb.Min.y + (r.bb.GetHeight() - ImGui::GetFontSize()) * 0.5f;
			draw->AddText(ImVec2(r.bb.Min.x, y), col, label, ImGui::FindRenderedTextEnd(label));
		}
	}

	Fonts& fonts() { return loadedFonts; }
	float scale() { return uiScale; }

	ImU32 mix(ImU32 a, ImU32 b, float t) {
		t = std::clamp(t, 0.f, 1.f);
		auto channel = [&](int shift) {
			float x = static_cast<float>((a >> shift) & 0xFF);
			float y = static_cast<float>((b >> shift) & 0xFF);
			return static_cast<ImU32>(x + (y - x) * t + 0.5f) << shift;
		};
		return channel(IM_COL32_R_SHIFT) | channel(IM_COL32_G_SHIFT) | channel(IM_COL32_B_SHIFT) | channel(IM_COL32_A_SHIFT);
	}

	float animate(ImGuiID id, float target, float speed) {
		float* value = ImGui::GetStateStorage()->GetFloatRef(id, target);
		float dt = std::min(ImGui::GetIO().DeltaTime, 0.1f);
		*value += (target - *value) * (1.f - std::exp(-speed * dt));
		if (std::fabs(target - *value) < 0.0005f)
			*value = target;
		return *value;
	}

	void setup(float dpiScale) {
		uiScale = dpiScale;
		float s = uiScale;

		loadedFonts.body = addFont("C:\\Windows\\Fonts\\segoeui.ttf", 15.f * s);
		loadedFonts.medium = addFont("C:\\Windows\\Fonts\\seguisb.ttf", 14.f * s);
		loadedFonts.small = addFont("C:\\Windows\\Fonts\\seguisb.ttf", 11.f * s);
		loadedFonts.title = addFont("C:\\Windows\\Fonts\\seguisb.ttf", 17.f * s);
		ImGui::GetIO().FontDefault = loadedFonts.body;

		ImGuiStyle& style = ImGui::GetStyle();
		style.WindowPadding = ImVec2(20, 18);
		style.WindowRounding = 14;
		style.WindowBorderSize = 1;
		style.ChildRounding = 10;
		style.ChildBorderSize = 1;
		style.FrameRounding = 7;
		style.FramePadding = ImVec2(10, 6);
		style.ItemSpacing = ImVec2(12, 4);
		style.ItemInnerSpacing = ImVec2(8, 4);
		style.ScrollbarSize = 6;
		style.ScrollbarRounding = 6;
		style.WindowMinSize = ImVec2(100, 60);
		style.AntiAliasedFill = true;
		style.AntiAliasedLines = true;
		style.ScaleAllSizes(s);

		ImVec4* c = style.Colors;
		c[ImGuiCol_WindowBg] = ImGui::ColorConvertU32ToFloat4(color::window);
		c[ImGuiCol_ChildBg] = ImGui::ColorConvertU32ToFloat4(color::card);
		c[ImGuiCol_PopupBg] = ImGui::ColorConvertU32ToFloat4(color::card);
		c[ImGuiCol_Border] = ImGui::ColorConvertU32ToFloat4(color::border);
		c[ImGuiCol_BorderShadow] = ImVec4(0, 0, 0, 0);
		c[ImGuiCol_Text] = ImGui::ColorConvertU32ToFloat4(color::text);
		c[ImGuiCol_TextDisabled] = ImGui::ColorConvertU32ToFloat4(color::muted);
		c[ImGuiCol_FrameBg] = ImGui::ColorConvertU32ToFloat4(color::window);
		c[ImGuiCol_FrameBgHovered] = ImGui::ColorConvertU32ToFloat4(color::hover);
		c[ImGuiCol_FrameBgActive] = ImGui::ColorConvertU32ToFloat4(color::hover);
		c[ImGuiCol_TextSelectedBg] = ImVec4(1, 1, 1, 0.18f);
		c[ImGuiCol_ScrollbarBg] = ImVec4(0, 0, 0, 0);
		c[ImGuiCol_ScrollbarGrab] = ImGui::ColorConvertU32ToFloat4(color::track);
		c[ImGuiCol_NavHighlight] = ImVec4(0, 0, 0, 0);
	}

	bool beginCard(const char* title, float width) {
		float s = uiScale;
		ImGui::PushStyleVar(ImGuiStyleVar_WindowPadding, ImVec2(16 * s, 14 * s));
		ImGui::PushStyleVar(ImGuiStyleVar_ItemSpacing, ImVec2(8 * s, 2 * s));
		bool open = ImGui::BeginChild(title, ImVec2(width, 0),
			ImGuiChildFlags_Borders | ImGuiChildFlags_AutoResizeY | ImGuiChildFlags_AlwaysUseWindowPadding,
			ImGuiWindowFlags_NoScrollbar | ImGuiWindowFlags_NoScrollWithMouse);
		ImGui::PopStyleVar(1);

		ImGui::PushFont(loadedFonts.small);
		ImGui::PushStyleColor(ImGuiCol_Text, ImGui::ColorConvertU32ToFloat4(color::muted));
		ImGui::TextUnformatted(title, ImGui::FindRenderedTextEnd(title));
		ImGui::PopStyleColor();
		ImGui::PopFont();
		ImGui::Dummy(ImVec2(0, 4 * s));
		return open;
	}

	void endCard() {
		ImGui::EndChild();
		ImGui::PopStyleVar(1);
	}

	bool toggle(const char* label, bool* value) {
		float s = uiScale;
		Row r = row(label, 30 * s);
		if (!r.visible)
			return false;

		if (r.pressed) {
			*value = !*value;
			ImGui::MarkItemEdited(r.id);
		}

		float t = animate(r.id, *value ? 1.f : 0.f, 18.f);
		float h = animate(subId(r.id, "hover"), r.hovered ? 1.f : 0.f, 20.f);
		ImDrawList* draw = ImGui::GetWindowDrawList();

		labelText(r, label, mix(color::muted, color::text, std::max(t, h * 0.7f)));

		ImVec2 size(30 * s, 17 * s);
		ImVec2 min(r.bb.Max.x - size.x, r.bb.Min.y + (r.bb.GetHeight() - size.y) * 0.5f);
		draw->AddRectFilled(min, min + size, mix(mix(color::track, IM_COL32(52, 52, 58, 255), h * 0.6f), color::accent, t), size.y * 0.5f);

		float radius = size.y * 0.5f - 3 * s;
		float x = min.x + size.y * 0.5f + (size.x - size.y) * t;
		draw->AddCircleFilled(ImVec2(x, min.y + size.y * 0.5f), radius, mix(color::muted, color::window, t), 32);
		return r.pressed;
	}

	bool sliderFloat(const char* label, float* value, float min, float max, const char* format) {
		float s = uiScale;
		Row r = row(label, 42 * s, ImGuiButtonFlags_PressedOnClick);
		if (!r.visible)
			return false;

		ImDrawList* draw = ImGui::GetWindowDrawList();
		ImRect track(ImVec2(r.bb.Min.x, r.bb.Min.y + 30 * s), ImVec2(r.bb.Max.x, r.bb.Min.y + 33 * s));

		bool changed = false;
		if (r.held) {
			float t = std::clamp((ImGui::GetIO().MousePos.x - track.Min.x) / track.GetWidth(), 0.f, 1.f);
			float next = min + (max - min) * t;
			if (next != *value) {
				*value = next;
				changed = true;
				ImGui::MarkItemEdited(r.id);
			}
		}

		float target = (max > min) ? std::clamp((*value - min) / (max - min), 0.f, 1.f) : 0.f;
		float fill = animate(r.id, target, r.held ? 40.f : 18.f);
		float active = animate(subId(r.id, "active"), (r.hovered || r.held) ? 1.f : 0.f, 18.f);

		float textY = r.bb.Min.y + 4 * s;
		draw->AddText(ImVec2(r.bb.Min.x, textY), mix(color::muted, color::text, active), label, ImGui::FindRenderedTextEnd(label));

		char buffer[32];
		snprintf(buffer, sizeof(buffer), format, *value);
		ImVec2 valueSize = ImGui::CalcTextSize(buffer);
		draw->AddText(ImVec2(r.bb.Max.x - valueSize.x, textY), mix(color::muted, color::text, active * 0.8f), buffer);

		draw->AddRectFilled(track.Min, track.Max, color::track, 2 * s);
		float fillX = track.Min.x + track.GetWidth() * fill;
		draw->AddRectFilled(track.Min, ImVec2(fillX, track.Max.y), color::accent, 2 * s);

		float knob = (4.f + 2.f * active) * s;
		draw->AddCircleFilled(ImVec2(fillX, track.GetCenter().y), knob, color::accent, 32);
		return changed;
	}

	bool sliderInt(const char* label, int* value, int min, int max, const char* format) {
		float s = uiScale;
		Row r = row(label, 42 * s, ImGuiButtonFlags_PressedOnClick);
		if (!r.visible)
			return false;

		ImDrawList* draw = ImGui::GetWindowDrawList();
		ImRect track(ImVec2(r.bb.Min.x, r.bb.Min.y + 30 * s), ImVec2(r.bb.Max.x, r.bb.Min.y + 33 * s));

		bool changed = false;
		if (r.held) {
			float t = std::clamp((ImGui::GetIO().MousePos.x - track.Min.x) / track.GetWidth(), 0.f, 1.f);
			int next = min + static_cast<int>(std::lround((max - min) * t));
			if (next != *value) {
				*value = next;
				changed = true;
				ImGui::MarkItemEdited(r.id);
			}
		}

		float target = (max > min) ? std::clamp(static_cast<float>(*value - min) / (max - min), 0.f, 1.f) : 0.f;
		float fill = animate(r.id, target, r.held ? 40.f : 18.f);
		float active = animate(subId(r.id, "active"), (r.hovered || r.held) ? 1.f : 0.f, 18.f);

		float textY = r.bb.Min.y + 4 * s;
		draw->AddText(ImVec2(r.bb.Min.x, textY), mix(color::muted, color::text, active), label, ImGui::FindRenderedTextEnd(label));

		char buffer[32];
		snprintf(buffer, sizeof(buffer), format, *value);
		ImVec2 valueSize = ImGui::CalcTextSize(buffer);
		draw->AddText(ImVec2(r.bb.Max.x - valueSize.x, textY), mix(color::muted, color::text, active * 0.8f), buffer);

		draw->AddRectFilled(track.Min, track.Max, color::track, 2 * s);
		float fillX = track.Min.x + track.GetWidth() * fill;
		draw->AddRectFilled(track.Min, ImVec2(fillX, track.Max.y), color::accent, 2 * s);

		float knob = (4.f + 2.f * active) * s;
		draw->AddCircleFilled(ImVec2(fillX, track.GetCenter().y), knob, color::accent, 32);
		return changed;
	}

	bool segmented(const char* label, int* value, const char* const items[], int count) {
		float s = uiScale;
		Row r = row(label, 32 * s);
		if (!r.visible)
			return false;

		ImDrawList* draw = ImGui::GetWindowDrawList();
		labelText(r, label, color::muted);

		float segment = 0;
		for (int i = 0; i < count; i++)
			segment = std::max(segment, ImGui::CalcTextSize(items[i]).x + 22 * s);
		float width = segment * count;
		ImRect control(ImVec2(r.bb.Max.x - width, r.bb.Min.y + 4 * s), ImVec2(r.bb.Max.x, r.bb.Max.y - 4 * s));

		bool changed = false;
		if (r.pressed && control.Contains(ImGui::GetIO().MousePos)) {
			int index = std::clamp(static_cast<int>((ImGui::GetIO().MousePos.x - control.Min.x) / segment), 0, count - 1);
			if (index != *value) {
				*value = index;
				changed = true;
				ImGui::MarkItemEdited(r.id);
			}
		}

		draw->AddRectFilled(control.Min, control.Max, color::window, 7 * s);
		draw->AddRect(control.Min, control.Max, color::border, 7 * s);

		float x = animate(r.id, static_cast<float>(*value) * segment, 20.f);
		ImVec2 pillMin(control.Min.x + x + 2 * s, control.Min.y + 2 * s);
		ImVec2 pillMax(control.Min.x + x + segment - 2 * s, control.Max.y - 2 * s);
		draw->AddRectFilled(pillMin, pillMax, IM_COL32(40, 40, 46, 255), 5 * s);

		ImVec2 mouse = ImGui::GetIO().MousePos;
		for (int i = 0; i < count; i++) {
			ImRect cell(ImVec2(control.Min.x + segment * i, control.Min.y), ImVec2(control.Min.x + segment * (i + 1), control.Max.y));
			bool hoverCell = r.hovered && cell.Contains(mouse);
			float selected = animate(subId(r.id, items[i]), i == *value ? 1.f : (hoverCell ? 0.45f : 0.f), 18.f);
			ImVec2 textSize = ImGui::CalcTextSize(items[i]);
			draw->AddText(ImVec2(cell.GetCenter().x - textSize.x * 0.5f, cell.GetCenter().y - textSize.y * 0.5f),
				mix(color::muted, color::text, selected), items[i]);
		}
		return changed;
	}

	bool chips(const char* label, int* mask, const char* const items[], int count) {
		float s = uiScale;
		Row r = row(label, 32 * s);
		if (!r.visible)
			return false;

		ImDrawList* draw = ImGui::GetWindowDrawList();
		labelText(r, label, color::muted);

		float gap = 5 * s;
		float total = -gap;
		float widths[16];
		for (int i = 0; i < count && i < 16; i++) {
			widths[i] = ImGui::CalcTextSize(items[i]).x + 18 * s;
			total += widths[i] + gap;
		}

		bool changed = false;
		ImVec2 mouse = ImGui::GetIO().MousePos;
		float x = r.bb.Max.x - total;
		for (int i = 0; i < count && i < 16; i++) {
			ImRect chip(ImVec2(x, r.bb.Min.y + 4 * s), ImVec2(x + widths[i], r.bb.Max.y - 4 * s));
			bool on = (*mask >> i) & 1;
			bool hoverChip = r.hovered && chip.Contains(mouse);

			if (r.pressed && chip.Contains(mouse)) {
				*mask ^= 1 << i;
				on = !on;
				changed = true;
				ImGui::MarkItemEdited(r.id);
			}

			float t = animate(subId(r.id, items[i]), on ? 1.f : 0.f, 18.f);
			float h = animate(subId(subId(r.id, items[i]), "hover"), hoverChip ? 1.f : 0.f, 20.f);
			draw->AddRectFilled(chip.Min, chip.Max, mix(mix(color::window, color::hover, h), color::accent, t), 7 * s);
			draw->AddRect(chip.Min, chip.Max, mix(color::border, color::accent, t), 7 * s);

			ImVec2 textSize = ImGui::CalcTextSize(items[i]);
			draw->AddText(ImVec2(chip.GetCenter().x - textSize.x * 0.5f, chip.GetCenter().y - textSize.y * 0.5f),
				mix(mix(color::muted, color::text, h), color::window, t), items[i]);
			x += widths[i] + gap;
		}
		return changed;
	}

	const char* keyName(int vk) {
		static char buffer[64];
		switch (vk) {
		case 0: return "None";
		case VK_LBUTTON: return "Mouse 1";
		case VK_RBUTTON: return "Mouse 2";
		case VK_MBUTTON: return "Mouse 3";
		case VK_XBUTTON1: return "Mouse 4";
		case VK_XBUTTON2: return "Mouse 5";
		}

		UINT scan = MapVirtualKeyA(static_cast<UINT>(vk), MAPVK_VK_TO_VSC);
		switch (vk) {
		case VK_INSERT: case VK_DELETE: case VK_HOME: case VK_END: case VK_PRIOR: case VK_NEXT:
		case VK_LEFT: case VK_RIGHT: case VK_UP: case VK_DOWN: case VK_RCONTROL: case VK_RMENU:
		case VK_DIVIDE: case VK_NUMLOCK:
			scan |= 0x100;
			break;
		}
		if (GetKeyNameTextA(static_cast<LONG>(scan << 16), buffer, sizeof(buffer)) > 0)
			return buffer;
		snprintf(buffer, sizeof(buffer), "Key %d", vk);
		return buffer;
	}

	bool keybind(const char* label, int* key) {
		float s = uiScale;
		Row r = row(label, 32 * s);
		if (!r.visible)
			return false;

		ImDrawList* draw = ImGui::GetWindowDrawList();
		bool capturing = capturingKey == r.id;
		bool changed = false;

		if (r.pressed)
			capturingKey = capturing ? 0 : r.id;

		if (capturing && !r.pressed) {
			for (int vk = 2; vk < 255; vk++) {
				if (vk == VK_SHIFT || vk == VK_CONTROL || vk == VK_MENU)
					continue;
				if (!(GetAsyncKeyState(vk) & 0x8000))
					continue;

				if (vk == VK_ESCAPE) {
					capturingKey = 0;
				}
				else {
					*key = (vk == VK_BACK || vk == VK_DELETE) ? 0 : vk;
					capturingKey = 0;
					changed = true;
					ImGui::MarkItemEdited(r.id);
				}
				break;
			}
		}

		labelText(r, label, color::muted);

		const char* text = capturingKey == r.id ? "Press a key" : keyName(*key);
		ImVec2 textSize = ImGui::CalcTextSize(text);
		float width = std::max(textSize.x + 24 * s, 84 * s);
		ImRect box(ImVec2(r.bb.Max.x - width, r.bb.Min.y + 4 * s), ImVec2(r.bb.Max.x, r.bb.Max.y - 4 * s));

		float h = animate(r.id, r.hovered ? 1.f : 0.f, 20.f);
		float c = animate(subId(r.id, "capture"), capturingKey == r.id ? 1.f : 0.f, 14.f);
		draw->AddRectFilled(box.Min, box.Max, mix(color::window, color::hover, std::max(h, c)), 7 * s);
		draw->AddRect(box.Min, box.Max, mix(color::border, IM_COL32(90, 90, 98, 255), c), 7 * s);

		float pulse = capturingKey == r.id ? 0.55f + 0.45f * std::sin(static_cast<float>(ImGui::GetTime()) * 6.f) : 1.f;
		ImU32 textColor = mix(color::muted, color::text, std::max(h, c));
		textColor = (textColor & ~IM_COL32_A_MASK) | (static_cast<ImU32>(255 * pulse) << IM_COL32_A_SHIFT);
		draw->AddText(ImVec2(box.GetCenter().x - textSize.x * 0.5f, box.GetCenter().y - textSize.y * 0.5f), textColor, text);
		return changed;
	}

	bool button(const char* label, float width) {
		float s = uiScale;
		ImGuiWindow* window = ImGui::GetCurrentWindow();
		if (window->SkipItems)
			return false;

		ImGuiID id = window->GetID(label);
		ImVec2 textSize = ImGui::CalcTextSize(label, nullptr, true);
		ImVec2 pos = window->DC.CursorPos;
		float w = width > 0 ? width : textSize.x + 28 * s;
		ImRect bb(pos, pos + ImVec2(w, 32 * s));
		ImGui::ItemSize(bb);
		if (!ImGui::ItemAdd(bb, id))
			return false;

		bool hovered, held;
		bool pressed = ImGui::ButtonBehavior(bb, id, &hovered, &held);
		float h = animate(id, held ? 1.f : (hovered ? 0.6f : 0.f), 20.f);

		ImDrawList* draw = ImGui::GetWindowDrawList();
		draw->AddRectFilled(bb.Min, bb.Max, mix(color::window, IM_COL32(36, 36, 41, 255), h), 8 * s);
		draw->AddRect(bb.Min, bb.Max, mix(color::border, IM_COL32(70, 70, 78, 255), h), 8 * s);
		draw->AddText(ImVec2(bb.GetCenter().x - textSize.x * 0.5f, bb.GetCenter().y - textSize.y * 0.5f),
			mix(color::muted, color::text, 0.5f + h * 0.5f), label, ImGui::FindRenderedTextEnd(label));
		return pressed;
	}

	void infoRow(const char* label, const char* value, ImU32 valueColor) {
		float s = uiScale;
		Row r = row(label, 26 * s);
		if (!r.visible)
			return;

		labelText(r, label, color::muted);
		ImVec2 textSize = ImGui::CalcTextSize(value);
		float maxWidth = r.bb.GetWidth() * 0.62f;
		ImVec2 at(r.bb.Max.x - std::min(textSize.x, maxWidth), r.bb.Min.y + (r.bb.GetHeight() - textSize.y) * 0.5f);
		ImGui::GetWindowDrawList()->PushClipRect(ImVec2(r.bb.Max.x - maxWidth, r.bb.Min.y), r.bb.Max, true);
		ImGui::GetWindowDrawList()->AddText(at, valueColor, value);
		ImGui::GetWindowDrawList()->PopClipRect();
	}

	bool tabs(int* value, const char* const items[], int count) {
		float s = uiScale;
		ImGuiWindow* window = ImGui::GetCurrentWindow();
		ImDrawList* draw = window->DrawList;
		ImGuiID id = window->GetID("##tabs");
		bool changed = false;

		float gap = 18 * s;
		ImVec2 start = window->DC.CursorPos;
		float x = start.x;
		float lineX = 0, lineW = 0;

		for (int i = 0; i < count; i++) {
			ImVec2 size = ImGui::CalcTextSize(items[i]);
			ImRect bb(ImVec2(x, start.y), ImVec2(x + size.x, start.y + size.y + 10 * s));
			ImGuiID itemId = subId(id, items[i]);
			ImGui::ItemSize(ImRect(bb.Min, bb.Max));
			ImGui::ItemAdd(bb, itemId);

			bool hovered, held;
			if (ImGui::ButtonBehavior(bb, itemId, &hovered, &held) && *value != i) {
				*value = i;
				changed = true;
			}

			float t = animate(itemId, i == *value ? 1.f : (hovered ? 0.5f : 0.f), 18.f);
			draw->AddText(ImVec2(x, start.y), mix(color::faint, color::text, t), items[i]);
			if (i == *value) {
				lineX = x - start.x;
				lineW = size.x;
			}

			x += size.x + gap;
			if (i + 1 < count)
				ImGui::SameLine(0, gap);
		}

		float animX = animate(subId(id, "x"), lineX, 18.f);
		float animW = animate(subId(id, "w"), lineW, 18.f);
		float y = start.y + ImGui::GetFontSize() + 7 * s;
		draw->AddRectFilled(ImVec2(start.x + animX, y), ImVec2(start.x + animX + animW, y + 2 * s), color::accent, 1 * s);
		return changed;
	}
}

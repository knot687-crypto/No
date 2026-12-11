#include "triggerbot.hpp"
#include <chrono>
#include <cstdio>
#include <timeapi.h>

#ifndef CREATE_WAITABLE_TIMER_HIGH_RESOLUTION
#define CREATE_WAITABLE_TIMER_HIGH_RESOLUTION 0x00000002
#endif

namespace {
	using Clock = std::chrono::steady_clock;

	double millisecondsSince(Clock::time_point start, Clock::time_point now) {
		return std::chrono::duration<double, std::milli>(now - start).count();
	}
}

void Triggerbot::start(const Settings& initial) {
	updateSettings(initial);
	running = true;
	cacheThread = std::thread(&Triggerbot::cacheLoop, this);
	worldThread = std::thread(&Triggerbot::worldLoop, this);
	scanThread = std::thread(&Triggerbot::scanLoop, this);
}

void Triggerbot::stop() {
	if (!running.exchange(false))
		return;
	if (scanThread.joinable())
		scanThread.join();
	if (worldThread.joinable())
		worldThread.join();
	if (cacheThread.joinable())
		cacheThread.join();
}

void Triggerbot::updateSettings(const Settings& next) {
	std::lock_guard lock(settingsLock);
	settings = next;
}

TriggerStatus Triggerbot::status() const {
	std::lock_guard lock(statusLock);
	return state;
}

std::string Triggerbot::debugReport() const {
	TriggerStatus st = status();
	auto snap = roblox.snapshot();
	auto world = roblox.world();
	const Offsets& o = snap->offsets;

	auto hex = [](uintptr_t value) {
		char text[32];
		snprintf(text, sizeof(text), "0x%llX", static_cast<unsigned long long>(value));
		return std::string(text);
	};

	std::string r = "Onyx debug report\n";
	r += "client " + (st.processVersion.empty() ? std::string("?") : st.processVersion) + ", dump " + st.offsetVersion + ", offsets " + st.offsetSource + "\n";
	r += "attached " + std::to_string(st.attached) + ", in game " + std::to_string(snap->valid) + "\n";
	r += "DataModel " + hex(snap->dataModel) + ", Workspace " + hex(snap->workspace) + ", VisualEngine " + hex(snap->visualEngine) + "\n";
	r += "local character " + hex(snap->localCharacter) + ", characters " + std::to_string(snap->characters.size())
		+ ", targets " + std::to_string(snap->enemies.size()) + "\n";
	size_t partRefs = 0, readable = 0;
	for (const Target& target : snap->enemies)
		for (const PartRef& part : target.parts) {
			partRefs++;
			PartState state;
			readable += roblox.readPart(o, part.primitive, state);
		}
	r += "target parts " + std::to_string(partRefs) + ", readable " + std::to_string(readable) + "\n";
	r += "layout: " + snap->layoutDetail + "\n";
	r += "using Primitive +" + hex(o.basePartPrimitive) + ", CFrame " + hex(o.primitiveRotation) + ", Position " + hex(o.primitivePosition)
		+ ", Size " + hex(o.primitiveSize) + "\n";
	char walk[96];
	snprintf(walk, sizeof(walk), "map parts %zu (moving %zu), walk %.1f ms%s\n", world->occluders.size(), world->moving, world->walkMs,
		world->truncated ? ", truncated" : "");
	r += walk;
	r += "\n" + snap->layoutDebug;
	return r;
}

void Triggerbot::cacheLoop() {
	while (running) {
		if (reloadRequested.exchange(false)) {
			{
				std::lock_guard lock(statusLock);
				state.offsetSource = "loading";
			}
			std::vector<std::string> urls;
			{
				std::lock_guard lock(settingsLock);
				urls = settings.offsetUrls;
			}
			OffsetsLoadResult loaded = loadOffsets(urls);
			roblox.offsets = loaded.offsets;
			roblox.resetLayout();

			std::lock_guard lock(statusLock);
			state.offsetSource = loaded.offsets.source;
			state.offsetDetail = loaded.detail;
			state.offsetVersion = loaded.offsets.robloxVersion;
		}

		if (!roblox.ensureAttached()) {
			for (int i = 0; i < 10 && running && !reloadRequested; i++)
				Sleep(100);
			continue;
		}

		// Respawns and joins are picked up within one refresh; parts are re-validated every scan anyway.
		roblox.refresh();
		Sleep(100);
	}
}

void Triggerbot::worldLoop() {
	// Moving parts are re-read every 100 ms; the whole Workspace is re-walked every 3 s
	// so parts that spawn, despawn or change CanQuery/Transparency are picked up.
	Clock::time_point lastWalk{};
	while (running) {
		bool wanted;
		{
			std::lock_guard lock(settingsLock);
			wanted = settings.enabled && settings.wallCheck;
		}

		if (!wanted || !roblox.attached()) {
			Sleep(100);
			lastWalk = {};
			continue;
		}

		auto now = Clock::now();
		bool walk = millisecondsSince(lastWalk, now) >= 3000.0;
		roblox.refreshWorld(walk);
		if (walk)
			lastWalk = Clock::now();
		Sleep(100);
	}
}

bool Triggerbot::occluded(const Settings& s, const WorldSnapshot& world, const Ray& ray, float distance) {
	// Anything that sits in front of the target by more than this counts as cover.
	const float limit = distance - 0.01f;

	for (const Occluder& part : world.occluders) {
		// Same filters a gun's raycast applies.
		if (!part.canQuery)
			continue;
		if (s.wallIgnoreInvisible && part.transparency >= 0.99f)
			continue;
		if (s.wallIgnoreNonCollidable && !part.canCollide)
			continue;

		// Bounding sphere reject: behind the camera, beyond the target or off to the side.
		Vec3 toCenter = part.position - ray.origin;
		float along = toCenter.dot(ray.direction);
		if (along + part.radius < 0.f || along - part.radius > limit)
			continue;
		float side = toCenter.dot(toCenter) - along * along;
		if (side > part.radius * part.radius)
			continue;

		float hit = 0;
		if (intersectSolid(ray, part.shape, part.rotation, part.position, part.half, limit, hit))
			return true;
	}
	return false;
}

bool Triggerbot::activationHeld(const Settings& s) {
	bool down = s.triggerKey > 0 && (GetAsyncKeyState(s.triggerKey) & 0x8000);

	switch (static_cast<Activation>(s.activation)) {
	case Activation::Always:
		return true;
	case Activation::Hold:
		return down;
	case Activation::Toggle:
		if (down && !toggleKeyWasDown)
			toggleState = !toggleState;
		toggleKeyWasDown = down;
		return toggleState;
	}
	return false;
}

void Triggerbot::setButton(bool down) {
	if (buttonDown == down)
		return;

	INPUT input{};
	input.type = INPUT_MOUSE;
	input.mi.dwFlags = down ? MOUSEEVENTF_LEFTDOWN : MOUSEEVENTF_LEFTUP;
	SendInput(1, &input, sizeof(INPUT));
	buttonDown = down;
}

Triggerbot::Hit Triggerbot::evaluate(const Settings& s, const Snapshot& snap, const WorldSnapshot& world, HWND window) const {
	Hit hit;

	ViewMatrix matrix;
	if (!roblox.readViewMatrix(snap, matrix))
		return hit;

	RECT client{};
	if (!GetClientRect(window, &client))
		return hit;
	float width = static_cast<float>(client.right - client.left);
	float height = static_cast<float>(client.bottom - client.top);

	float px = width * 0.5f, py = height * 0.5f;
	if (static_cast<AimPoint>(s.aimPoint) == AimPoint::Cursor) {
		POINT cursor{};
		if (!GetCursorPos(&cursor) || !ScreenToClient(window, &cursor))
			return hit;
		if (cursor.x < 0 || cursor.y < 0 || cursor.x >= width || cursor.y >= height)
			return hit;
		px = static_cast<float>(cursor.x);
		py = static_cast<float>(cursor.y);
	}

	Ray ray;
	if (!buildRay(matrix, px, py, width, height, ray))
		return hit;

	// Test every part of every living player and keep only the closest one along the ray.
	// A teammate or an unselected limb in front of the target blocks the shot, exactly as it would in game.
	float nearest = s.maxDistance;
	const Target* nearestTarget = nullptr;
	const PartRef* nearestPart = nullptr;

	for (const Target& target : snap.enemies) {
		if (roblox.readHealth(snap.offsets, target.humanoid) <= 0.f)
			continue;

		for (const PartRef& part : target.parts) {
			PartState state;
			if (!roblox.readPart(snap.offsets, part.primitive, state))
				continue;

			float distance = 0;
			if (intersectBox(ray, state.rotation, state.position, state.size * (0.5f * s.hitboxScale), nearest, distance)) {
				nearest = distance;
				nearestTarget = &target;
				nearestPart = &part;
			}
		}
	}

	if (!nearestTarget)
		return hit;

	hit.found = true;
	hit.primitive = nearestPart->primitive;
	hit.name = nearestTarget->name;
	hit.distance = nearest;
	bool enemy = !(s.teamCheck && nearestTarget->teammate);
	hit.valid = enemy && (nearestPart->group & s.hitboxes);

	// Only a shot that would fire anyway pays for the wall test.
	if (hit.valid && s.wallCheck && world.workspace && occluded(s, world, ray, nearest)) {
		hit.valid = false;
		hit.blocked = true;
	}
	return hit;
}

void Triggerbot::scanLoop() {
	timeBeginPeriod(1);
	HANDLE timer = CreateWaitableTimerExW(nullptr, nullptr, CREATE_WAITABLE_TIMER_HIGH_RESOLUTION, TIMER_ALL_ACCESS);

	enum class Phase { Idle, Pressed, Cooldown } phase = Phase::Idle;
	Clock::time_point onTargetSince{}, pressedAt{}, cooldownUntil{}, lastPublish{}, rateWindow = Clock::now();
	bool tracking = false;
	double scanMicros = 0, scanRate = 0;
	int scansInWindow = 0;

	while (running) {
		Settings s;
		{
			std::lock_guard lock(settingsLock);
			s = settings;
		}

		auto snap = roblox.snapshot();
		auto world = roblox.world();
		HWND window = roblox.window();
		bool focused = !s.requireFocus || (window && GetForegroundWindow() == window);
		bool activated = activationHeld(s);
		// Never fire on an unverified part layout: wrong offsets must mean no shots, not random ones.
		bool armed = s.enabled && roblox.attached() && snap->valid && snap->layoutKnown && window && focused && activated;

		Hit hit;
		if (armed) {
			auto begin = Clock::now();
			hit = evaluate(s, *snap, *world, window);
			double micros = std::chrono::duration<double, std::micro>(Clock::now() - begin).count();
			scanMicros = scanMicros == 0 ? micros : scanMicros * 0.95 + micros * 0.05;
		}
		lastHitPrimitive = hit.valid ? hit.primitive : 0;

		bool onTarget = armed && hit.valid;
		auto now = Clock::now();

		switch (phase) {
		case Phase::Idle:
			if (!onTarget) {
				tracking = false;
				break;
			}
			if (!tracking) {
				tracking = true;
				onTargetSince = now;
			}
			if (millisecondsSince(onTargetSince, now) >= s.reactionMs) {
				setButton(true);
				pressedAt = now;
				phase = Phase::Pressed;
			}
			break;

		case Phase::Pressed: {
			double held = millisecondsSince(pressedAt, now);
			bool release = !armed
				|| (static_cast<FireMode>(s.fireMode) == FireMode::Tap && held >= s.holdMs)
				|| (static_cast<FireMode>(s.fireMode) == FireMode::Hold && !onTarget && held >= s.holdMs);
			if (release) {
				setButton(false);
				cooldownUntil = now + std::chrono::milliseconds(s.cooldownMs);
				phase = Phase::Cooldown;
			}
			break;
		}

		case Phase::Cooldown:
			if (now >= cooldownUntil) {
				tracking = false;
				phase = Phase::Idle;
			}
			break;
		}

		scansInWindow++;
		if (millisecondsSince(rateWindow, now) >= 1000.0) {
			scanRate = scansInWindow * 1000.0 / millisecondsSince(rateWindow, now);
			scansInWindow = 0;
			rateWindow = now;
		}

		if (millisecondsSince(lastPublish, now) >= 15.0) {
			lastPublish = now;
			std::lock_guard lock(statusLock);
			state.attached = roblox.attached();
			state.inGame = snap->valid;
			state.armed = armed;
			state.onTarget = onTarget;
			state.firing = buttonDown;
			state.players = static_cast<int>(snap->enemies.size());
			state.worldParts = s.wallCheck ? static_cast<int>(world->occluders.size()) : -1;
			state.behindWall = hit.blocked;
			state.layoutKnown = snap->layoutKnown;
			state.layoutDetail = snap->layoutDetail;
			state.target = hit.found ? hit.name : std::string{};
			state.distance = hit.distance;
			state.scanMicros = scanMicros;
			state.scanRate = scanRate;
			state.processVersion = snap->processVersion;
		}

		// ~2 kHz polling; the scan itself is a handful of reads per player.
		if (timer) {
			LARGE_INTEGER due{};
			due.QuadPart = -5000;
			SetWaitableTimer(timer, &due, 0, nullptr, nullptr, FALSE);
			WaitForSingleObject(timer, 5);
		}
		else {
			Sleep(1);
		}
	}

	setButton(false);
	if (timer)
		CloseHandle(timer);
	timeEndPeriod(1);
}

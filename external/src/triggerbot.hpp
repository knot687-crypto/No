#pragma once
#include "config.hpp"
#include "roblox.hpp"
#include <atomic>
#include <mutex>
#include <string>
#include <thread>

struct TriggerStatus {
	bool attached = false;
	bool inGame = false;
	bool armed = false;
	bool onTarget = false;
	bool firing = false;
	int players = 0;
	int worldParts = 0;
	bool layoutKnown = false;
	std::string layoutDetail;
	bool behindWall = false;
	std::string target;
	float distance = 0;
	double scanMicros = 0;
	double scanRate = 0;

	std::string offsetSource = "loading";
	std::string offsetDetail;
	std::string offsetVersion;
	std::string processVersion;
};

class Triggerbot {
public:
	explicit Triggerbot(Roblox& roblox) : roblox(roblox) {}
	~Triggerbot() { stop(); }

	void start(const Settings& initial);
	void stop();

	void updateSettings(const Settings& settings);
	void reloadOffsets() { reloadRequested = true; }

	TriggerStatus status() const;
	// Plain-text report of what was found in memory, for troubleshooting.
	std::string debugReport() const;
	uintptr_t hitPrimitive() const { return lastHitPrimitive.load(); }

private:
	struct Hit {
		bool found = false;
		bool valid = false;
		bool blocked = false;
		uintptr_t primitive = 0;
		std::string name;
		float distance = 0;
	};

	void cacheLoop();
	void worldLoop();
	void scanLoop();
	Hit evaluate(const Settings& s, const Snapshot& snap, const WorldSnapshot& world, HWND window) const;
	static bool occluded(const Settings& s, const WorldSnapshot& world, const Ray& ray, float distance);
	bool activationHeld(const Settings& s);
	void setButton(bool down);

	Roblox& roblox;
	std::thread cacheThread, worldThread, scanThread;
	std::atomic<bool> running = false;
	std::atomic<bool> reloadRequested = true;
	std::atomic<uintptr_t> lastHitPrimitive = 0;

	mutable std::mutex settingsLock;
	Settings settings;

	mutable std::mutex statusLock;
	TriggerStatus state;

	bool buttonDown = false;
	bool toggleState = false;
	bool toggleKeyWasDown = false;
};

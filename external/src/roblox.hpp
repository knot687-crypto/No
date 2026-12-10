#pragma once
#include "memory.hpp"
#include "offsets.hpp"
#include "geometry.hpp"
#include <atomic>
#include <memory>
#include <mutex>
#include <string>
#include <unordered_map>
#include <vector>

enum HitboxGroup : uint8_t {
	GroupHead = 1 << 0,
	GroupTorso = 1 << 1,
	GroupArms = 1 << 2,
	GroupLegs = 1 << 3,
};

struct PartRef {
	uintptr_t primitive = 0;
	uint8_t group = 0;
};

struct Target {
	uintptr_t player = 0;
	bool teammate = false;
	uintptr_t humanoid = 0;
	std::string name;
	std::vector<PartRef> parts;
};

// Addresses resolved by the slow tree walk; the hot loop only reads values through them.
struct Snapshot {
	bool valid = false;
	Offsets offsets;
	uintptr_t visualEngine = 0;
	uintptr_t localCharacter = 0;
	std::vector<Target> enemies;
	std::string processVersion;
};

struct PartState {
	Mat3 rotation;
	Vec3 position;
	Vec3 size;
};

class Roblox {
public:
	Memory memory;
	Offsets offsets;

	bool attached() const { return attachedFlag.load(); }
	HWND window() const { return windowHandle.load(); }

	// Owned by the cache thread: attaches, tracks the window and rebuilds the snapshot.
	bool ensureAttached();

	// Walks DataModel -> Players -> characters. Call at a low rate.
	void refresh();
	std::shared_ptr<const Snapshot> snapshot() const;

	// Hot-path reads take the offsets captured in the snapshot they came from.
	bool readViewMatrix(const Snapshot& snap, ViewMatrix& out) const;
	bool readPart(const Offsets& o, uintptr_t primitive, PartState& out) const;
	float readHealth(const Offsets& o, uintptr_t humanoid) const;

private:
	std::vector<uintptr_t> children(uintptr_t instance) const;
	std::string name(uintptr_t instance) const;
	std::string className(uintptr_t instance);
	uintptr_t findChildOfClass(uintptr_t instance, const char* cls);
	std::string versionOfProcess() const;

	std::atomic<bool> attachedFlag = false;
	std::atomic<HWND> windowHandle = nullptr;
	mutable std::mutex snapshotLock;
	std::shared_ptr<const Snapshot> current = std::make_shared<Snapshot>();
	std::unordered_map<uintptr_t, std::string> classNames;
};

uint8_t hitboxGroupFor(const std::string& partName);

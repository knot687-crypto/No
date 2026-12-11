#pragma once
#include "memory.hpp"
#include "offsets.hpp"
#include "geometry.hpp"
#include <atomic>
#include <memory>
#include <mutex>
#include <string>
#include <unordered_map>
#include <unordered_set>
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
	uintptr_t character = 0;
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
	uintptr_t workspace = 0;
	uintptr_t localCharacter = 0;
	std::vector<uintptr_t> characters; // every player's character, never treated as a wall
	std::vector<Target> enemies;
	std::string processVersion;

	uintptr_t dataModel = 0;
	bool layoutKnown = false;   // Primitive CFrame/Size offsets verified against live parts
	std::string layoutDetail;
	std::string layoutDebug;    // raw memory around a live part, for the debug report
};

struct PartState {
	Mat3 rotation;
	Vec3 position;
	Vec3 size;
};

// A map part that can stand between the camera and a target.
struct Occluder {
	Mat3 rotation;
	Vec3 position;
	Vec3 half;
	float radius = 0; // bounding sphere, for a cheap reject before the exact test
	float transparency = 0;
	uint8_t shape = ShapeBlock;
	bool canQuery = true;
	bool canCollide = true;
};

struct WorldSnapshot {
	uintptr_t workspace = 0;
	std::vector<Occluder> occluders;
	size_t moving = 0;
	double walkMs = 0;
	bool truncated = false;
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
	// Forget the verified Primitive layout (after new offsets are loaded).
	void resetLayout() { layout = {}; }
	std::shared_ptr<const Snapshot> snapshot() const;

	// Owned by the world thread. A walk re-reads the Workspace tree; otherwise only moving parts are re-read.
	void refreshWorld(bool walk);
	std::shared_ptr<const WorldSnapshot> world() const;

	// Hot-path reads take the offsets captured in the snapshot they came from.
	bool readViewMatrix(const Snapshot& snap, ViewMatrix& out) const;
	bool readPart(const Offsets& o, uintptr_t primitive, PartState& out) const;
	float readHealth(const Offsets& o, uintptr_t humanoid) const;

private:
	struct WorldPart {
		uintptr_t primitive = 0;
		uint8_t shape = ShapeBlock;
		bool anchored = true;
		bool canQuery = true;
		bool canCollide = true;
		float transparency = 0;
		bool stateValid = false;
		PartState state{};
	};

	struct PendingPart {
		uintptr_t part = 0;
		uint8_t group = 0;
		bool root = false;
	};

	struct Layout {
		bool known = false;
		uintptr_t primitive = 0, rotation = 0, position = 0, size = 0;
		std::string detail = "waiting for a character";
		std::string debug;
		int skipped = 0;
	};

	void calibrate(const Offsets& o, const std::vector<std::vector<PendingPart>>& characters);

	std::vector<uintptr_t> children(const Offsets& o, uintptr_t instance) const;
	std::string name(const Offsets& o, uintptr_t instance) const;
	std::string className(const Offsets& o, uintptr_t instance);
	uintptr_t findChildOfClass(const Offsets& o, uintptr_t instance, const char* cls);
	std::string versionOfProcess() const;
	void walkWorld(const Snapshot& snap);
	void publishWorld(uintptr_t workspace);

	std::atomic<bool> attachedFlag = false;
	std::atomic<HWND> windowHandle = nullptr;
	Layout layout; // cache thread only
	mutable std::mutex snapshotLock;
	std::shared_ptr<const Snapshot> current = std::make_shared<Snapshot>();

	std::mutex classLock;
	std::unordered_map<uintptr_t, std::string> classNames;

	// World thread only.
	std::vector<WorldPart> worldParts;
	uintptr_t worldWorkspace = 0;
	double lastWalkMs = 0;
	bool lastWalkTruncated = false;

	mutable std::mutex worldLock;
	std::shared_ptr<const WorldSnapshot> currentWorld = std::make_shared<WorldSnapshot>();
};

uint8_t hitboxGroupFor(const std::string& partName);

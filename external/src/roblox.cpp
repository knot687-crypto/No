#include "roblox.hpp"
#include <algorithm>
#include <chrono>
#include <cstring>

uint8_t hitboxGroupFor(const std::string& partName) {
	static const std::unordered_map<std::string, uint8_t> groups = {
		{ "Head", GroupHead },
		{ "Torso", GroupTorso }, { "UpperTorso", GroupTorso }, { "LowerTorso", GroupTorso },
		{ "Left Arm", GroupArms }, { "Right Arm", GroupArms },
		{ "LeftUpperArm", GroupArms }, { "LeftLowerArm", GroupArms }, { "LeftHand", GroupArms },
		{ "RightUpperArm", GroupArms }, { "RightLowerArm", GroupArms }, { "RightHand", GroupArms },
		{ "Left Leg", GroupLegs }, { "Right Leg", GroupLegs },
		{ "LeftUpperLeg", GroupLegs }, { "LeftLowerLeg", GroupLegs }, { "LeftFoot", GroupLegs },
		{ "RightUpperLeg", GroupLegs }, { "RightLowerLeg", GroupLegs }, { "RightFoot", GroupLegs },
	};
	auto it = groups.find(partName);
	return it == groups.end() ? 0 : it->second;
}

bool Roblox::ensureAttached() {
	if (attachedFlag && memory.alive()) {
		windowHandle = memory.window();
		return true;
	}

	if (attachedFlag) {
		attachedFlag = false;
		windowHandle = nullptr;
		{
			std::lock_guard lock(classLock);
			classNames.clear();
		}
		{
			std::lock_guard lock(snapshotLock);
			current = std::make_shared<Snapshot>();
		}
		{
			std::lock_guard lock(worldLock);
			currentWorld = std::make_shared<WorldSnapshot>();
		}
		Sleep(50);
	}

	if (!memory.attach(L"RobloxPlayerBeta.exe"))
		return false;
	windowHandle = memory.window();
	attachedFlag = true;
	return true;
}

std::vector<uintptr_t> Roblox::children(const Offsets& o, uintptr_t instance) const {
	std::vector<uintptr_t> out;
	uintptr_t container = memory.read<uintptr_t>(instance + o.instanceChildrenStart);
	if (!container)
		return out;

	uintptr_t begin = memory.read<uintptr_t>(container);
	uintptr_t end = memory.read<uintptr_t>(container + o.instanceChildrenEnd);
	if (!begin || end <= begin)
		return out;

	// Each entry is a shared_ptr<Instance>: object pointer followed by the control block.
	size_t count = std::min<size_t>((end - begin) / 0x10, 65536);
	std::vector<uintptr_t> raw(count * 2);
	if (!memory.readRaw(begin, raw.data(), raw.size() * sizeof(uintptr_t)))
		return out;

	out.reserve(count);
	for (size_t i = 0; i < count; i++)
		if (raw[i * 2])
			out.push_back(raw[i * 2]);
	return out;
}

std::string Roblox::name(const Offsets& o, uintptr_t instance) const {
	uintptr_t pointer = memory.read<uintptr_t>(instance + o.instanceName);
	return pointer ? memory.readString(pointer) : std::string{};
}

std::string Roblox::className(const Offsets& o, uintptr_t instance) {
	uintptr_t descriptor = memory.read<uintptr_t>(instance + o.instanceClassDescriptor);
	if (!descriptor)
		return {};

	{
		std::lock_guard lock(classLock);
		auto it = classNames.find(descriptor);
		if (it != classNames.end())
			return it->second;
	}

	uintptr_t pointer = memory.read<uintptr_t>(descriptor + o.classDescriptorName);
	std::string cls = pointer ? memory.readString(pointer) : std::string{};
	if (!cls.empty()) {
		std::lock_guard lock(classLock);
		classNames.emplace(descriptor, cls);
	}
	return cls;
}

uintptr_t Roblox::findChildOfClass(const Offsets& o, uintptr_t instance, const char* cls) {
	for (uintptr_t child : children(o, instance))
		if (className(o, child) == cls)
			return child;
	return 0;
}

void Roblox::refresh() {
	const Offsets o = offsets;
	auto next = std::make_shared<Snapshot>();
	next->offsets = o;
	next->processVersion = versionOfProcess();

	uintptr_t base = memory.base();
	uintptr_t fake = memory.read<uintptr_t>(base + o.fakeDataModelPointer);
	uintptr_t dataModel = fake ? memory.read<uintptr_t>(fake + o.fakeDataModelReal) : 0;
	next->visualEngine = memory.read<uintptr_t>(base + o.visualEnginePointer);

	if (dataModel) {
		uintptr_t workspace = memory.read<uintptr_t>(dataModel + o.dataModelWorkspace);
		next->workspace = workspace && className(o, workspace) == "Workspace" ? workspace : findChildOfClass(o, dataModel, "Workspace");
	}

	uintptr_t players = dataModel ? findChildOfClass(o, dataModel, "Players") : 0;
	uintptr_t localPlayer = players ? memory.read<uintptr_t>(players + o.playersLocalPlayer) : 0;

	if (players && localPlayer && next->visualEngine) {
		next->valid = true;
		next->localCharacter = memory.read<uintptr_t>(localPlayer + o.playerCharacter);
		if (next->localCharacter)
			next->characters.push_back(next->localCharacter);
		uintptr_t localTeam = memory.read<uintptr_t>(localPlayer + o.playerTeam);

		for (uintptr_t player : children(o, players)) {
			if (player == localPlayer || className(o, player) != "Player")
				continue;

			uintptr_t character = memory.read<uintptr_t>(player + o.playerCharacter);
			if (!character || character == next->localCharacter)
				continue;
			next->characters.push_back(character);

			uintptr_t team = memory.read<uintptr_t>(player + o.playerTeam);

			Target target;
			target.player = player;
			target.character = character;
			target.teammate = localTeam && team == localTeam;
			target.name = name(o, player);

			for (uintptr_t child : children(o, character)) {
				std::string cls = className(o, child);
				if (cls == "Humanoid") {
					target.humanoid = child;
					continue;
				}
				if (cls != "Part" && cls != "MeshPart")
					continue;

				uint8_t group = hitboxGroupFor(name(o, child));
				uintptr_t primitive = group ? memory.read<uintptr_t>(child + o.basePartPrimitive) : 0;
				if (primitive)
					target.parts.push_back({ primitive, group });
			}

			if (target.humanoid && !target.parts.empty())
				next->enemies.push_back(std::move(target));
		}
	}

	std::lock_guard lock(snapshotLock);
	current = std::move(next);
}

namespace {
	// Every class that is a physical BasePart in a live game. Terrain is skipped on purpose.
	bool isPartClass(const std::string& cls) {
		static const std::unordered_set<std::string> classes = {
			"Part", "MeshPart", "UnionOperation", "IntersectOperation", "WedgePart", "CornerWedgePart",
			"TrussPart", "SpawnLocation", "Seat", "VehicleSeat", "SkateboardPlatform", "PartOperation",
		};
		return classes.count(cls) != 0;
	}

	// Classes whose Shape property is meaningful (Part and its subclasses).
	bool hasShapeProperty(const std::string& cls) {
		return cls == "Part" || cls == "SpawnLocation" || cls == "Seat";
	}

	// Containers that never hold map geometry, or hold things a gun ray ignores.
	bool skipSubtree(const std::string& cls) {
		return cls == "Camera" // first-person viewmodels live here
			|| cls == "Terrain"
			|| cls == "Accessory" || cls == "Accoutrement" || cls == "Hat" || cls == "Tool";
	}

	constexpr size_t kMaxWorldParts = 200000;
	constexpr size_t kMaxWorldNodes = 600000;
}

void Roblox::walkWorld(const Snapshot& snap) {
	const Offsets& o = snap.offsets;
	auto begin = std::chrono::steady_clock::now();

	std::unordered_set<uintptr_t> skip(snap.characters.begin(), snap.characters.end());
	std::vector<WorldPart> parts;
	parts.reserve(worldParts.size() + 256);

	std::vector<std::pair<uintptr_t, int>> stack = { { snap.workspace, 0 } };
	size_t visited = 0;
	bool truncated = false;

	while (!stack.empty()) {
		auto [instance, depth] = stack.back();
		stack.pop_back();

		for (uintptr_t child : children(o, instance)) {
			if (++visited > kMaxWorldNodes || parts.size() >= kMaxWorldParts) {
				truncated = true;
				stack.clear();
				break;
			}
			if (skip.count(child))
				continue;

			std::string cls = className(o, child);
			if (cls.empty() || skipSubtree(cls))
				continue;

			if (!isPartClass(cls)) {
				if (depth < 64)
					stack.push_back({ child, depth + 1 });
				continue;
			}

			WorldPart part;
			part.primitive = memory.read<uintptr_t>(child + o.basePartPrimitive);
			if (!part.primitive)
				continue;

			uint8_t flags = memory.read<uint8_t>(part.primitive + o.primitiveFlags);
			part.anchored = flags & o.flagAnchored;
			part.canCollide = flags & o.flagCanCollide;
			part.canQuery = flags & o.flagCanQuery;
			part.transparency = memory.read<float>(child + o.basePartTransparency);
			if (!std::isfinite(part.transparency))
				part.transparency = 0;

			if (cls == "WedgePart")
				part.shape = ShapeWedge;
			else if (hasShapeProperty(cls)) {
				uint8_t shape = memory.read<uint8_t>(child + o.basePartShape);
				part.shape = shape <= ShapeCornerWedge ? shape : static_cast<uint8_t>(ShapeBlock);
			}
			// MeshPart, unions, trusses and corner wedges keep their box, which can only over-block.

			part.stateValid = readPart(o, part.primitive, part.state);
			if (part.stateValid)
				parts.push_back(part);
		}
	}

	worldParts = std::move(parts);
	worldWorkspace = snap.workspace;
	lastWalkTruncated = truncated;
	lastWalkMs = std::chrono::duration<double, std::milli>(std::chrono::steady_clock::now() - begin).count();
}

void Roblox::publishWorld(uintptr_t workspace) {
	auto next = std::make_shared<WorldSnapshot>();
	next->workspace = workspace;
	next->walkMs = lastWalkMs;
	next->truncated = lastWalkTruncated;
	next->occluders.reserve(worldParts.size());

	for (const WorldPart& part : worldParts) {
		if (!part.stateValid)
			continue;
		if (!part.anchored)
			next->moving++;

		Occluder occluder;
		occluder.rotation = part.state.rotation;
		occluder.position = part.state.position;
		occluder.half = part.state.size * 0.5f;
		occluder.radius = occluder.half.length();
		occluder.transparency = part.transparency;
		occluder.shape = part.shape;
		occluder.canQuery = part.canQuery;
		occluder.canCollide = part.canCollide;
		next->occluders.push_back(occluder);
	}

	std::lock_guard lock(worldLock);
	currentWorld = std::move(next);
}

void Roblox::refreshWorld(bool walk) {
	auto snap = snapshot();
	if (!snap->valid || !snap->workspace) {
		worldParts.clear();
		worldWorkspace = 0;
		std::lock_guard lock(worldLock);
		currentWorld = std::make_shared<WorldSnapshot>();
		return;
	}

	if (walk || snap->workspace != worldWorkspace) {
		walkWorld(*snap);
	}
	else {
		// Anchored parts cannot move; only re-read the ones physics can push around.
		for (WorldPart& part : worldParts)
			if (!part.anchored)
				part.stateValid = readPart(snap->offsets, part.primitive, part.state);
	}

	publishWorld(snap->workspace);
}

std::shared_ptr<const WorldSnapshot> Roblox::world() const {
	std::lock_guard lock(worldLock);
	return currentWorld;
}

std::shared_ptr<const Snapshot> Roblox::snapshot() const {
	std::lock_guard lock(snapshotLock);
	return current;
}

bool Roblox::readViewMatrix(const Snapshot& snap, ViewMatrix& out) const {
	return snap.visualEngine && memory.readRaw(snap.visualEngine + snap.offsets.visualEngineViewMatrix, out.m, sizeof(out.m)) && out.valid();
}

bool Roblox::readPart(const Offsets& o, uintptr_t primitive, PartState& out) const {
	// One read covering rotation, position and size.
	uintptr_t low = std::min({ o.primitiveRotation, o.primitivePosition, o.primitiveSize });
	uintptr_t high = std::max({ o.primitiveRotation + 36, o.primitivePosition + 12, o.primitiveSize + 12 });
	if (high - low > 0x400)
		return false;

	uint8_t buffer[0x400];
	if (!memory.readRaw(primitive + low, buffer, high - low))
		return false;

	memcpy(out.rotation.m, buffer + (o.primitiveRotation - low), 36);
	memcpy(&out.position, buffer + (o.primitivePosition - low), 12);
	memcpy(&out.size, buffer + (o.primitiveSize - low), 12);

	// Reject freed or half-written primitives instead of trusting them.
	if (!out.position.finite() || !out.size.finite())
		return false;
	if (out.size.x <= 0 || out.size.y <= 0 || out.size.z <= 0 || out.size.x > 2048 || out.size.y > 2048 || out.size.z > 2048)
		return false;
	for (int i = 0; i < 3; i++) {
		float length = out.rotation.axis(i).length();
		if (!(length > 0.98f && length < 1.02f))
			return false;
	}
	return true;
}

float Roblox::readHealth(const Offsets& o, uintptr_t humanoid) const {
	float health = 0;
	return memory.readRaw(humanoid + o.humanoidHealth, &health, sizeof(health)) && std::isfinite(health) ? health : 0.f;
}

std::string Roblox::versionOfProcess() const {
	const std::wstring& path = memory.imagePath();
	size_t at = path.find(L"version-");
	if (at == std::wstring::npos)
		return {};
	size_t end = path.find_first_of(L"\\/", at);
	std::wstring version = path.substr(at, end == std::wstring::npos ? std::wstring::npos : end - at);
	return std::string(version.begin(), version.end());
}

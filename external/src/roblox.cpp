#include "roblox.hpp"
#include <algorithm>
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
		classNames.clear();
		{
			std::lock_guard lock(snapshotLock);
			current = std::make_shared<Snapshot>();
		}
		Sleep(50);
	}

	if (!memory.attach(L"RobloxPlayerBeta.exe"))
		return false;
	windowHandle = memory.window();
	attachedFlag = true;
	return true;
}

std::vector<uintptr_t> Roblox::children(uintptr_t instance) const {
	std::vector<uintptr_t> out;
	uintptr_t container = memory.read<uintptr_t>(instance + offsets.instanceChildrenStart);
	if (!container)
		return out;

	uintptr_t begin = memory.read<uintptr_t>(container);
	uintptr_t end = memory.read<uintptr_t>(container + offsets.instanceChildrenEnd);
	if (!begin || end <= begin)
		return out;

	// Each entry is a shared_ptr<Instance>: object pointer followed by the control block.
	size_t count = std::min<size_t>((end - begin) / 0x10, 8192);
	std::vector<uintptr_t> raw(count * 2);
	if (!memory.readRaw(begin, raw.data(), raw.size() * sizeof(uintptr_t)))
		return out;

	out.reserve(count);
	for (size_t i = 0; i < count; i++)
		if (raw[i * 2])
			out.push_back(raw[i * 2]);
	return out;
}

std::string Roblox::name(uintptr_t instance) const {
	uintptr_t pointer = memory.read<uintptr_t>(instance + offsets.instanceName);
	return pointer ? memory.readString(pointer) : std::string{};
}

std::string Roblox::className(uintptr_t instance) {
	uintptr_t descriptor = memory.read<uintptr_t>(instance + offsets.instanceClassDescriptor);
	if (!descriptor)
		return {};

	auto it = classNames.find(descriptor);
	if (it != classNames.end())
		return it->second;

	uintptr_t pointer = memory.read<uintptr_t>(descriptor + offsets.classDescriptorName);
	std::string cls = pointer ? memory.readString(pointer) : std::string{};
	if (!cls.empty())
		classNames.emplace(descriptor, cls);
	return cls;
}

uintptr_t Roblox::findChildOfClass(uintptr_t instance, const char* cls) {
	for (uintptr_t child : children(instance))
		if (className(child) == cls)
			return child;
	return 0;
}

void Roblox::refresh() {
	auto next = std::make_shared<Snapshot>();
	next->offsets = offsets;
	next->processVersion = versionOfProcess();

	uintptr_t base = memory.base();
	uintptr_t fake = memory.read<uintptr_t>(base + offsets.fakeDataModelPointer);
	uintptr_t dataModel = fake ? memory.read<uintptr_t>(fake + offsets.fakeDataModelReal) : 0;
	next->visualEngine = memory.read<uintptr_t>(base + offsets.visualEnginePointer);

	uintptr_t players = dataModel ? findChildOfClass(dataModel, "Players") : 0;
	uintptr_t localPlayer = players ? memory.read<uintptr_t>(players + offsets.playersLocalPlayer) : 0;

	if (players && localPlayer && next->visualEngine) {
		next->valid = true;
		next->localCharacter = memory.read<uintptr_t>(localPlayer + offsets.playerCharacter);
		uintptr_t localTeam = memory.read<uintptr_t>(localPlayer + offsets.playerTeam);

		for (uintptr_t player : children(players)) {
			if (player == localPlayer || className(player) != "Player")
				continue;

			uintptr_t character = memory.read<uintptr_t>(player + offsets.playerCharacter);
			if (!character || character == next->localCharacter)
				continue;

			uintptr_t team = memory.read<uintptr_t>(player + offsets.playerTeam);

			Target target;
			target.player = player;
			target.teammate = localTeam && team == localTeam;
			target.name = name(player);

			for (uintptr_t child : children(character)) {
				std::string cls = className(child);
				if (cls == "Humanoid") {
					target.humanoid = child;
					continue;
				}
				if (cls != "Part" && cls != "MeshPart")
					continue;

				uint8_t group = hitboxGroupFor(name(child));
				uintptr_t primitive = group ? memory.read<uintptr_t>(child + offsets.basePartPrimitive) : 0;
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

#pragma once
#include <cstdint>
#include <string>
#include <vector>

// Only the offsets the triggerbot actually reads.
struct Offsets {
	uintptr_t fakeDataModelPointer = 0x9b1ef88;
	uintptr_t fakeDataModelReal = 0x1f8;
	uintptr_t dataModelWorkspace = 0x168;
	uintptr_t visualEnginePointer = 0x8d17838;
	uintptr_t visualEngineViewMatrix = 0x1b0;

	uintptr_t instanceChildrenStart = 0x70;
	uintptr_t instanceChildrenEnd = 0x8;
	uintptr_t instanceName = 0x68;      // pointer to the name container
	uintptr_t instanceNameField = 0x0;  // std::string inside that container
	uintptr_t instanceClassDescriptor = 0x18;
	uintptr_t classDescriptorName = 0x8;

	uintptr_t playersLocalPlayer = 0x118;
	uintptr_t playerCharacter = 0x2d0;
	uintptr_t playerTeam = 0x310;
	uintptr_t humanoidHealth = 0x184;

	uintptr_t basePartPrimitive = 0x178;
	uintptr_t primitiveRotation = 0xc0;
	uintptr_t primitivePosition = 0xe4;
	uintptr_t primitiveSize = 0x1c4;

	// Wall check: what a part is made of and whether raycasts can hit it.
	uintptr_t basePartTransparency = 0x118;
	uintptr_t basePartShape = 0x1c0;
	uintptr_t primitiveFlags = 0x1be;
	uintptr_t flagAnchored = 0x2;
	uintptr_t flagCanCollide = 0x8;
	uintptr_t flagCanQuery = 0x20;

	std::string robloxVersion = "version-70bb79661b974de9";
	std::string source = "built-in";
};

struct OffsetsLoadResult {
	Offsets offsets;
	std::string detail;
};

// Tries every URL in order, then offsets.json next to the exe, then the built-in dump.
OffsetsLoadResult loadOffsets(const std::vector<std::string>& urls);

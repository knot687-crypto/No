#pragma once
#include <cstddef>
#include <cstdint>
#include <string>
#include <vector>

// Finds where a Primitive keeps its CFrame and Size by checking candidate offsets
// against live character parts, instead of trusting a derived offset blindly.

constexpr size_t kPrimitiveBlock = 0x1000;

struct LayoutSample {
	std::vector<uint8_t> block; // kPrimitiveBlock bytes read from the primitive
	size_t character = 0;       // parts of one character share this index
	bool root = false;          // HumanoidRootPart: always 2 x 2 x 1 times the body scale
	bool head = false;          // Head: sits above the root part along the root's up axis
};

// Rotation: every sample holds an orthonormal right-handed 3x3 (and not all a default identity).
bool rotationFits(const std::vector<LayoutSample>& samples, size_t offset);
// Position: sane coordinates, each character's parts within 15 studs, characters apart from each other,
// and (with a rotation offset) each head above its root part along the root's up axis.
constexpr size_t kNoRotation = static_cast<size_t>(-1);
bool positionFits(const std::vector<LayoutSample>& samples, size_t offset, size_t rotation = kNoRotation);
// Size: plausible body-part sizes, and the 2:2:1 HumanoidRootPart shape when one is sampled.
bool sizeFits(const std::vector<LayoutSample>& samples, size_t offset, size_t rotation, size_t position);

struct PrimitiveLayoutResult {
	size_t rotation = 0, position = 0, size = 0;
};

// Rotation first, then size, then position (the dump's offset, right after the rotation, then a scan).
bool findLayout(const std::vector<LayoutSample>& samples, size_t rotation, size_t position, size_t size, PrimitiveLayoutResult& out);

// Float view of a block, for the debug report.
std::string describeBlock(const std::vector<uint8_t>& block, size_t length);

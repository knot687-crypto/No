#pragma once
#include <cstddef>
#include <cstdint>
#include <string>
#include <vector>

// Finds where a Primitive keeps its CFrame and Size by checking candidate offsets
// against live character parts, instead of trusting a derived offset blindly.

constexpr size_t kPrimitiveBlock = 0x400;

struct LayoutSample {
	std::vector<uint8_t> block; // kPrimitiveBlock bytes read from the primitive
	size_t character = 0;       // parts of one character share this index
	bool root = false;          // HumanoidRootPart: always 2 x 2 x 1 times the body scale
};

// A CFrame offset is accepted when every sample holds an orthonormal right-handed
// rotation followed by a sane position, and each character's parts sit together.
bool cframeFits(const std::vector<LayoutSample>& samples, size_t offset);
bool findCFrame(const std::vector<LayoutSample>& samples, size_t preferred, size_t& out);

// A Size offset is accepted when every part has a plausible body-part size and,
// when a HumanoidRootPart is sampled, it has the 2:2:1 root shape.
bool sizeFits(const std::vector<LayoutSample>& samples, size_t offset, size_t cframe);
bool findSize(const std::vector<LayoutSample>& samples, size_t preferred, size_t cframe, size_t& out);

// Float view of a block, for the debug report.
std::string describeBlock(const std::vector<uint8_t>& block, size_t length);

#include "calibrate.hpp"
#include <cmath>
#include <cstdio>
#include <cstring>

namespace {
	struct V {
		float x, y, z;
	};

	float dot(V a, V b) { return a.x * b.x + a.y * b.y + a.z * b.z; }
	float distance(V a, V b) { return std::sqrt((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y) + (a.z - b.z) * (a.z - b.z)); }
	bool finite(V v) { return std::isfinite(v.x) && std::isfinite(v.y) && std::isfinite(v.z); }

	V vecAt(const LayoutSample& s, size_t offset) {
		V v;
		memcpy(&v, s.block.data() + offset, sizeof(v));
		return v;
	}

	bool rotationAt(const LayoutSample& s, size_t offset) {
		float m[9];
		memcpy(m, s.block.data() + offset, sizeof(m));
		for (float f : m)
			if (!std::isfinite(f))
				return false;
		V c0{ m[0], m[3], m[6] }, c1{ m[1], m[4], m[7] }, c2{ m[2], m[5], m[8] };
		const float tolerance = 0.02f;
		if (std::fabs(dot(c0, c0) - 1) > tolerance || std::fabs(dot(c1, c1) - 1) > tolerance || std::fabs(dot(c2, c2) - 1) > tolerance)
			return false;
		if (std::fabs(dot(c0, c1)) > tolerance || std::fabs(dot(c0, c2)) > tolerance || std::fabs(dot(c1, c2)) > tolerance)
			return false;
		float det = m[0] * (m[4] * m[8] - m[5] * m[7]) - m[1] * (m[3] * m[8] - m[5] * m[6]) + m[2] * (m[3] * m[7] - m[4] * m[6]);
		return det > 0.95f;
	}

	bool near(float a, float b, float ratio) { return std::fabs(a - b) <= std::fabs(b) * ratio; }
}

namespace {
	bool overlaps(size_t a, size_t aLength, size_t b, size_t bLength) { return a < b + bLength && b < a + aLength; }

	bool isIdentity(const LayoutSample& s, size_t offset) {
		static const float identity[9] = { 1, 0, 0, 0, 1, 0, 0, 0, 1 };
		float m[9];
		memcpy(m, s.block.data() + offset, sizeof(m));
		for (int i = 0; i < 9; i++)
			if (std::fabs(m[i] - identity[i]) > 1e-4f)
				return false;
		return true;
	}
}

bool rotationFits(const std::vector<LayoutSample>& samples, size_t offset) {
	if (samples.size() < 3 || offset % 4 || offset + 36 > kPrimitiveBlock)
		return false;
	size_t identities = 0;
	for (const LayoutSample& s : samples) {
		if (s.block.size() < kPrimitiveBlock || !rotationAt(s, offset))
			return false;
		identities += isIdentity(s, offset);
	}
	// Live characters almost never all face exactly along the default axes.
	return identities < samples.size();
}

bool positionFits(const std::vector<LayoutSample>& samples, size_t offset, size_t rotation) {
	if (samples.size() < 3 || offset % 4 || offset + 12 > kPrimitiveBlock)
		return false;

	size_t awayFromOrigin = 0;
	for (const LayoutSample& s : samples) {
		if (s.block.size() < kPrimitiveBlock)
			return false;
		V p = vecAt(s, offset);
		if (!finite(p) || std::fabs(p.x) > 1e5f || std::fabs(p.y) > 1e5f || std::fabs(p.z) > 1e5f)
			return false;
		if (dot(p, p) > 1e-4f)
			awayFromOrigin++;
	}
	if (awayFromOrigin * 2 < samples.size())
		return false;

	// A real position changes on every axis across parts and players; a component that is
	// bit-for-bit the same in every sample is a neighbouring field, not a coordinate.
	// Only applied across several characters: one character can stand perfectly axis-aligned.
	bool severalSampled = false;
	for (const LayoutSample& s : samples)
		severalSampled |= s.character != samples[0].character;
	for (int axis = 0; severalSampled && axis < 3; axis++) {
		bool varies = false;
		float first;
		memcpy(&first, samples[0].block.data() + offset + axis * 4, 4);
		for (const LayoutSample& s : samples) {
			float value;
			memcpy(&value, s.block.data() + offset + axis * 4, 4);
			varies |= value != first;
		}
		if (!varies)
			return false;
	}

	// Parts of one character are never far apart; different characters are not all on one point.
	bool charactersDiffer = false, severalCharacters = false;
	for (size_t i = 0; i < samples.size(); i++)
		for (size_t j = i + 1; j < samples.size(); j++) {
			float gap = distance(vecAt(samples[i], offset), vecAt(samples[j], offset));
			if (samples[i].character == samples[j].character) {
				if (gap > 15.f)
					return false;
			}
			else {
				severalCharacters = true;
				charactersDiffer |= gap > 0.5f;
			}
		}
	if (severalCharacters && !charactersDiffer)
		return false;

	// Anatomy: the head is 0.5 to 4 studs above the root part along the root's own up axis, and
	// close to that axis. A neighbouring field that only shares a component with the position fails this.
	if (rotation != kNoRotation) {
		size_t checked = 0, passed = 0;
		for (const LayoutSample& root : samples) {
			if (!root.root)
				continue;
			for (const LayoutSample& head : samples) {
				if (!head.head || head.character != root.character)
					continue;
				float m[9];
				memcpy(m, root.block.data() + rotation, sizeof(m));
				V up{ m[1], m[4], m[7] };
				V a = vecAt(root, offset), b = vecAt(head, offset);
				V delta{ b.x - a.x, b.y - a.y, b.z - a.z };
				float along = dot(delta, up);
				V side{ delta.x - up.x * along, delta.y - up.y * along, delta.z - up.z * along };
				checked++;
				passed += along >= 0.5f && along <= 4.f && dot(side, side) <= 1.5f * 1.5f;
			}
		}
		// Most characters must look upright; one mid-animation pose is allowed.
		if (checked && passed * 2 < checked + 1)
			return false;
	}
	return true;
}

bool sizeFits(const std::vector<LayoutSample>& samples, size_t offset, size_t rotation, size_t position) {
	if (samples.empty() || offset % 4 || offset + 12 > kPrimitiveBlock)
		return false;
	if (overlaps(offset, 12, rotation, 36) || overlaps(offset, 12, position, 12))
		return false;

	for (const LayoutSample& s : samples) {
		if (s.block.size() < kPrimitiveBlock)
			return false;
		V size = vecAt(s, offset);
		if (!finite(size))
			return false;
		for (float c : { size.x, size.y, size.z })
			if (c < 0.05f || c > 30.f)
				return false;
		if (s.root && !(near(size.y, size.x, 0.1f) && near(size.x, size.z * 2.f, 0.1f)))
			return false;
	}
	return true;
}

bool findLayout(const std::vector<LayoutSample>& samples, size_t rotation, size_t position, size_t size, PrimitiveLayoutResult& out) {
	PrimitiveLayoutResult found;
	bool anchored = false;
	for (const LayoutSample& s : samples)
		anchored |= s.root;

	// 1. Rotation: the dump's offset, else the first orthonormal 3x3.
	bool haveRotation = rotationFits(samples, rotation);
	found.rotation = rotation;
	for (size_t offset = 0; !haveRotation && offset + 36 <= kPrimitiveBlock; offset += 4)
		if (rotationFits(samples, offset)) {
			found.rotation = offset;
			haveRotation = true;
		}
	if (!haveRotation)
		return false;

	// 2. Size: very distinctive thanks to the 2:2:1 root part, so it is placed before the position.
	bool haveSize = sizeFits(samples, size, found.rotation, found.rotation);
	found.size = size;
	for (size_t offset = 0; anchored && !haveSize && offset + 12 <= kPrimitiveBlock; offset += 4)
		if (sizeFits(samples, offset, found.rotation, found.rotation)) {
			found.size = offset;
			haveSize = true;
		}
	if (!haveSize)
		return false;

	// 3. Position: the dump's offset, then right after the rotation (a CFrame), then a scan.
	auto usable = [&](size_t offset) {
		if (offset % 4 || offset + 12 > kPrimitiveBlock)
			return false;
		if (overlaps(offset, 12, found.rotation, 36) || overlaps(offset, 12, found.size, 12))
			return false;
		// A size-shaped vector (2:2:1 root) is never a world position.
		if (anchored && sizeFits(samples, offset, found.rotation, found.rotation))
			return false;
		return positionFits(samples, offset, found.rotation);
	};
	bool havePosition = false;
	for (size_t candidate : { position, found.rotation + 36 })
		if (!havePosition && usable(candidate)) {
			found.position = candidate;
			havePosition = true;
		}
	for (size_t offset = 0; !havePosition && offset + 12 <= kPrimitiveBlock; offset += 4)
		if (usable(offset)) {
			found.position = offset;
			havePosition = true;
		}
	if (!havePosition)
		return false;

	out = found;
	return true;
}

std::string describeBlock(const std::vector<uint8_t>& block, size_t length) {
	std::string text;
	char line[160];
	for (size_t offset = 0; offset + 16 <= length && offset + 16 <= block.size(); offset += 16) {
		float f[4];
		memcpy(f, block.data() + offset, sizeof(f));
		uint64_t q[2];
		memcpy(q, block.data() + offset, sizeof(q));
		snprintf(line, sizeof(line), "%03zX  %12.4g %12.4g %12.4g %12.4g   %016llX %016llX\n", offset, f[0], f[1], f[2], f[3],
			static_cast<unsigned long long>(q[0]), static_cast<unsigned long long>(q[1]));
		text += line;
	}
	return text;
}

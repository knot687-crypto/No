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

bool cframeFits(const std::vector<LayoutSample>& samples, size_t offset) {
	if (samples.size() < 3 || offset % 4 || offset + 48 > kPrimitiveBlock)
		return false;

	size_t awayFromOrigin = 0;
	for (const LayoutSample& s : samples) {
		if (s.block.size() < kPrimitiveBlock || !rotationAt(s, offset))
			return false;
		V p = vecAt(s, offset + 36);
		if (!finite(p) || std::fabs(p.x) > 1e5f || std::fabs(p.y) > 1e5f || std::fabs(p.z) > 1e5f)
			return false;
		if (dot(p, p) > 1e-4f)
			awayFromOrigin++;
	}
	// An identity rotation with a zero translation is a default value, not a placed part.
	if (awayFromOrigin * 2 < samples.size())
		return false;

	// Parts of one character are never far apart.
	for (size_t i = 0; i < samples.size(); i++)
		for (size_t j = i + 1; j < samples.size(); j++)
			if (samples[i].character == samples[j].character && distance(vecAt(samples[i], offset + 36), vecAt(samples[j], offset + 36)) > 15.f)
				return false;
	return true;
}

bool findCFrame(const std::vector<LayoutSample>& samples, size_t preferred, size_t& out) {
	if (cframeFits(samples, preferred)) {
		out = preferred;
		return true;
	}
	for (size_t offset = 0; offset + 48 <= kPrimitiveBlock; offset += 4) {
		if (cframeFits(samples, offset)) {
			out = offset;
			return true;
		}
	}
	return false;
}

bool sizeFits(const std::vector<LayoutSample>& samples, size_t offset, size_t cframe) {
	if (samples.empty() || offset % 4 || offset + 12 > kPrimitiveBlock)
		return false;
	if (offset + 12 > cframe && offset < cframe + 48)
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

bool findSize(const std::vector<LayoutSample>& samples, size_t preferred, size_t cframe, size_t& out) {
	if (sizeFits(samples, preferred, cframe)) {
		out = preferred;
		return true;
	}
	// Without a root part every small vector looks like a size; only search with that anchor.
	bool anchored = false;
	for (const LayoutSample& s : samples)
		anchored |= s.root;
	if (!anchored)
		return false;

	for (size_t offset = 0; offset + 12 <= kPrimitiveBlock; offset += 4) {
		if (sizeFits(samples, offset, cframe)) {
			out = offset;
			return true;
		}
	}
	return false;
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

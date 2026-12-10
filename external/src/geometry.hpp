#pragma once
#include <cmath>
#include <cfloat>

struct Vec3 {
	float x = 0, y = 0, z = 0;

	Vec3 operator+(const Vec3& o) const { return { x + o.x, y + o.y, z + o.z }; }
	Vec3 operator-(const Vec3& o) const { return { x - o.x, y - o.y, z - o.z }; }
	Vec3 operator*(float s) const { return { x * s, y * s, z * s }; }
	Vec3 operator-() const { return { -x, -y, -z }; }
	float dot(const Vec3& o) const { return x * o.x + y * o.y + z * o.z; }
	Vec3 cross(const Vec3& o) const { return { y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x }; }
	float length() const { return std::sqrt(dot(*this)); }
	bool finite() const { return std::isfinite(x) && std::isfinite(y) && std::isfinite(z); }
};

// Roblox stores CFrame rotation row-major; column i is the part's local axis i in world space.
struct Mat3 {
	float m[9];
	Vec3 axis(int i) const { return { m[i], m[3 + i], m[6 + i] }; }
	Vec3 transform(const Vec3& v) const {
		return { m[0] * v.x + m[1] * v.y + m[2] * v.z, m[3] * v.x + m[4] * v.y + m[5] * v.z, m[6] * v.x + m[7] * v.y + m[8] * v.z };
	}
};

// Row-major view-projection matrix from the VisualEngine: clip = M * (p, 1).
struct ViewMatrix {
	float m[16];

	Vec3 row(int r) const { return { m[r * 4], m[r * 4 + 1], m[r * 4 + 2] }; }

	bool valid() const {
		float sum = 0;
		for (float v : m) {
			if (!std::isfinite(v))
				return false;
			sum += std::fabs(v);
		}
		return sum > 0.001f;
	}

	bool project(const Vec3& p, float width, float height, float& sx, float& sy) const {
		float w = m[12] * p.x + m[13] * p.y + m[14] * p.z + m[15];
		if (w < 0.01f)
			return false;
		float cx = m[0] * p.x + m[1] * p.y + m[2] * p.z + m[3];
		float cy = m[4] * p.x + m[5] * p.y + m[6] * p.z + m[7];
		sx = (cx / w + 1.f) * 0.5f * width;
		sy = (1.f - cy / w) * 0.5f * height;
		return true;
	}
};

struct Ray {
	Vec3 origin;
	Vec3 direction;
};

// Exact pick ray through a viewport pixel, derived from the matrix alone.
// The eye is where clip x, y and w are all zero; the direction is the line whose
// clip x/w and y/w equal the pixel's NDC, oriented so that w (depth) grows along it.
inline bool buildRay(const ViewMatrix& vm, float px, float py, float width, float height, Ray& out) {
	if (width < 1 || height < 1)
		return false;

	float nx = 2.f * px / width - 1.f;
	float ny = 1.f - 2.f * py / height;

	Vec3 r0 = vm.row(0), r1 = vm.row(1), r3 = vm.row(3);
	Vec3 direction = (r0 - r3 * nx).cross(r1 - r3 * ny);
	float length = direction.length();
	if (length < 1e-12f)
		return false;
	direction = direction * (1.f / length);
	if (r3.dot(direction) < 0)
		direction = -direction;

	// Solve [r0; r1; r3] * eye = -(m3, m7, m15) with Cramer's rule, in double for stability.
	double a[3][3] = { { r0.x, r0.y, r0.z }, { r1.x, r1.y, r1.z }, { r3.x, r3.y, r3.z } };
	double b[3] = { -vm.m[3], -vm.m[7], -vm.m[15] };
	auto det3 = [](double c[3][3]) {
		return c[0][0] * (c[1][1] * c[2][2] - c[1][2] * c[2][1])
			- c[0][1] * (c[1][0] * c[2][2] - c[1][2] * c[2][0])
			+ c[0][2] * (c[1][0] * c[2][1] - c[1][1] * c[2][0]);
	};
	double det = det3(a);
	if (std::fabs(det) < 1e-18)
		return false;

	double eye[3];
	for (int column = 0; column < 3; column++) {
		double t[3][3];
		for (int r = 0; r < 3; r++)
			for (int c = 0; c < 3; c++)
				t[r][c] = c == column ? b[r] : a[r][c];
		eye[column] = det3(t) / det;
	}

	out.origin = { static_cast<float>(eye[0]), static_cast<float>(eye[1]), static_cast<float>(eye[2]) };
	out.direction = direction;
	return out.origin.finite();
}

// Slab test against an oriented box. Returns the entry distance along the ray (studs).
inline bool intersectBox(const Ray& ray, const Mat3& rotation, const Vec3& center, const Vec3& halfSize, float maxDistance, float& distance) {
	Vec3 delta = center - ray.origin;
	float tMin = 0.f, tMax = maxDistance;
	const float half[3] = { halfSize.x, halfSize.y, halfSize.z };

	for (int i = 0; i < 3; i++) {
		Vec3 axis = rotation.axis(i);
		float e = axis.dot(delta);
		float f = axis.dot(ray.direction);

		if (std::fabs(f) > 1e-9f) {
			float t1 = (e + half[i]) / f;
			float t2 = (e - half[i]) / f;
			if (t1 > t2) {
				float swap = t1;
				t1 = t2;
				t2 = swap;
			}
			tMin = t1 > tMin ? t1 : tMin;
			tMax = t2 < tMax ? t2 : tMax;
			if (tMin > tMax)
				return false;
		}
		else if (-e - half[i] > 0.f || -e + half[i] < 0.f) {
			return false;
		}
	}

	distance = tMin;
	return true;
}

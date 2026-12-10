#pragma once
#include <windows.h>
#include <cstdint>
#include <string>

// Read-only access to the Roblox process.
class Memory {
public:
	~Memory() { detach(); }

	bool attach(const wchar_t* processName);
	void detach();
	bool alive() const;

	DWORD pid() const { return processId; }
	uintptr_t base() const { return moduleBase; }
	HWND window();
	const std::wstring& imagePath() const { return path; }

	bool readRaw(uintptr_t address, void* out, size_t size) const;

	template <typename T>
	T read(uintptr_t address) const {
		T value{};
		readRaw(address, &value, sizeof(T));
		return value;
	}

	// MSVC std::string layout: 16 byte SSO buffer, size at +0x10, capacity at +0x18.
	std::string readString(uintptr_t address) const;

private:
	HANDLE handle = nullptr;
	DWORD processId = 0;
	uintptr_t moduleBase = 0;
	HWND cachedWindow = nullptr;
	std::wstring path;
};

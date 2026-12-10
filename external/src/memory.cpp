#include "memory.hpp"
#include <tlhelp32.h>

namespace {
	struct WindowSearch {
		DWORD pid;
		HWND found;
	};

	BOOL CALLBACK findWindow(HWND hwnd, LPARAM param) {
		auto* search = reinterpret_cast<WindowSearch*>(param);
		DWORD pid = 0;
		GetWindowThreadProcessId(hwnd, &pid);
		if (pid != search->pid || !IsWindowVisible(hwnd) || GetWindow(hwnd, GW_OWNER))
			return TRUE;

		wchar_t title[64]{};
		GetWindowTextW(hwnd, title, 64);
		if (wcscmp(title, L"Roblox") != 0)
			return TRUE;

		search->found = hwnd;
		return FALSE;
	}
}

bool Memory::attach(const wchar_t* processName) {
	detach();

	HANDLE snapshot = CreateToolhelp32Snapshot(TH32CS_SNAPPROCESS, 0);
	if (snapshot == INVALID_HANDLE_VALUE)
		return false;

	PROCESSENTRY32W entry{};
	entry.dwSize = sizeof(entry);
	for (BOOL ok = Process32FirstW(snapshot, &entry); ok; ok = Process32NextW(snapshot, &entry)) {
		if (_wcsicmp(entry.szExeFile, processName) == 0) {
			processId = entry.th32ProcessID;
			break;
		}
	}
	CloseHandle(snapshot);

	if (!processId)
		return false;

	handle = OpenProcess(PROCESS_VM_READ | PROCESS_QUERY_LIMITED_INFORMATION, FALSE, processId);
	if (!handle) {
		processId = 0;
		return false;
	}

	snapshot = CreateToolhelp32Snapshot(TH32CS_SNAPMODULE | TH32CS_SNAPMODULE32, processId);
	if (snapshot != INVALID_HANDLE_VALUE) {
		MODULEENTRY32W module{};
		module.dwSize = sizeof(module);
		for (BOOL ok = Module32FirstW(snapshot, &module); ok; ok = Module32NextW(snapshot, &module)) {
			if (_wcsicmp(module.szModule, processName) == 0) {
				moduleBase = reinterpret_cast<uintptr_t>(module.modBaseAddr);
				break;
			}
		}
		CloseHandle(snapshot);
	}

	wchar_t buffer[MAX_PATH * 2]{};
	DWORD length = static_cast<DWORD>(std::size(buffer));
	if (QueryFullProcessImageNameW(handle, 0, buffer, &length))
		path.assign(buffer, length);

	if (!moduleBase) {
		detach();
		return false;
	}
	return true;
}

void Memory::detach() {
	if (handle)
		CloseHandle(handle);
	handle = nullptr;
	processId = 0;
	moduleBase = 0;
	cachedWindow = nullptr;
	path.clear();
}

bool Memory::alive() const {
	DWORD code = 0;
	return handle && GetExitCodeProcess(handle, &code) && code == STILL_ACTIVE;
}

HWND Memory::window() {
	if (cachedWindow && IsWindow(cachedWindow))
		return cachedWindow;

	WindowSearch search{ processId, nullptr };
	EnumWindows(findWindow, reinterpret_cast<LPARAM>(&search));
	cachedWindow = search.found;
	return cachedWindow;
}

bool Memory::readRaw(uintptr_t address, void* out, size_t size) const {
	if (!handle || address < 0x10000 || address > 0x7FFFFFFFFFFF)
		return false;

	SIZE_T bytesRead = 0;
	return ReadProcessMemory(handle, reinterpret_cast<LPCVOID>(address), out, size, &bytesRead) && bytesRead == size;
}

std::string Memory::readString(uintptr_t address) const {
	struct {
		char buffer[16];
		uint64_t size;
		uint64_t capacity;
	} raw{};

	if (!readRaw(address, &raw, sizeof(raw)) || raw.size == 0 || raw.size > 512)
		return {};

	if (raw.capacity < 16)
		return std::string(raw.buffer, static_cast<size_t>(raw.size));

	std::string out(static_cast<size_t>(raw.size), '\0');
	uintptr_t pointer = 0;
	memcpy(&pointer, raw.buffer, sizeof(pointer));
	if (!readRaw(pointer, out.data(), out.size()))
		return {};
	return out;
}

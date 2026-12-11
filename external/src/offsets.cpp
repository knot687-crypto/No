#include "offsets.hpp"
#include <windows.h>
#include <winhttp.h>
#include <fstream>
#include <sstream>
#include <filesystem>
#include <nlohmann/json.hpp>

using nlohmann::json;

namespace {
	std::wstring widen(const std::string& text) {
		return std::wstring(text.begin(), text.end());
	}

	bool httpGet(const std::string& url, std::string& body, std::string& error) {
		std::wstring wideUrl = widen(url);
		URL_COMPONENTS parts{};
		parts.dwStructSize = sizeof(parts);
		wchar_t host[256]{}, path[2048]{};
		parts.lpszHostName = host;
		parts.dwHostNameLength = 256;
		parts.lpszUrlPath = path;
		parts.dwUrlPathLength = 2048;
		if (!WinHttpCrackUrl(wideUrl.c_str(), 0, 0, &parts)) {
			error = "bad url";
			return false;
		}

		HINTERNET session = WinHttpOpen(L"Mozilla/5.0 (Windows NT 10.0; Win64; x64)", WINHTTP_ACCESS_TYPE_AUTOMATIC_PROXY, nullptr, nullptr, 0);
		if (!session) {
			error = "winhttp unavailable";
			return false;
		}
		WinHttpSetTimeouts(session, 4000, 4000, 4000, 6000);

		HINTERNET connection = WinHttpConnect(session, host, parts.nPort, 0);
		HINTERNET request = connection ? WinHttpOpenRequest(connection, L"GET", path, nullptr, nullptr, nullptr,
			parts.nScheme == INTERNET_SCHEME_HTTPS ? WINHTTP_FLAG_SECURE : 0) : nullptr;

		bool ok = request
			&& WinHttpSendRequest(request, L"Accept: application/json\r\n", static_cast<DWORD>(-1), nullptr, 0, 0, 0)
			&& WinHttpReceiveResponse(request, nullptr);

		DWORD status = 0;
		if (ok) {
			DWORD size = sizeof(status);
			WinHttpQueryHeaders(request, WINHTTP_QUERY_STATUS_CODE | WINHTTP_QUERY_FLAG_NUMBER, nullptr, &status, &size, nullptr);
			for (DWORD available = 0; WinHttpQueryDataAvailable(request, &available) && available;) {
				std::string chunk(available, '\0');
				DWORD got = 0;
				if (!WinHttpReadData(request, chunk.data(), available, &got))
					break;
				body.append(chunk.data(), got);
			}
		}

		if (request) WinHttpCloseHandle(request);
		if (connection) WinHttpCloseHandle(connection);
		WinHttpCloseHandle(session);

		if (!ok) {
			error = "unreachable";
			return false;
		}
		if (status != 200) {
			error = body.find("Just a moment") != std::string::npos ? "blocked by Cloudflare" : "HTTP " + std::to_string(status);
			return false;
		}
		return true;
	}

	// Accepts both the decimal dump (offsets.json) and the hex-string dump (offsetshex.json).
	bool readOffset(const json& table, const char* group, const char* field, uintptr_t& out) {
		auto groupIt = table.find(group);
		if (groupIt == table.end() || !groupIt->is_object())
			return false;
		auto fieldIt = groupIt->find(field);
		if (fieldIt == groupIt->end())
			return false;

		uintptr_t value = 0;
		if (fieldIt->is_number_unsigned() || fieldIt->is_number_integer())
			value = fieldIt->get<uintptr_t>();
		else if (fieldIt->is_string())
			value = std::stoull(fieldIt->get<std::string>(), nullptr, 0);
		else
			return false;

		// The dumper writes 0x0 for fields it could not resolve; keep the known value then.
		if (value == 0)
			return false;
		out = value;
		return true;
	}

	bool parse(const std::string& text, Offsets& offsets, std::string& error) {
		json root = json::parse(text, nullptr, false);
		if (root.is_discarded() || !root.contains("Offsets")) {
			error = "not an offsets dump";
			return false;
		}

		const json& table = root["Offsets"];
		Offsets parsed;
		readOffset(table, "FakeDataModel", "Pointer", parsed.fakeDataModelPointer);
		readOffset(table, "FakeDataModel", "RealDataModel", parsed.fakeDataModelReal);
		readOffset(table, "DataModel", "Workspace", parsed.dataModelWorkspace);
		readOffset(table, "VisualEngine", "Pointer", parsed.visualEnginePointer);
		readOffset(table, "VisualEngine", "ViewMatrix", parsed.visualEngineViewMatrix);
		readOffset(table, "Instance", "ChildrenStart", parsed.instanceChildrenStart);
		readOffset(table, "Instance", "ChildrenEnd", parsed.instanceChildrenEnd);
		// projectone writes Name = NameContainer = pointer; RbxDumperV2 writes NameContainer = pointer
		// and Name = the string's offset inside it.
		uintptr_t nameContainer = 0, nameField = 0;
		bool hasContainer = readOffset(table, "Instance", "NameContainer", nameContainer);
		bool hasName = readOffset(table, "Instance", "Name", nameField);
		if (hasContainer) {
			parsed.instanceName = nameContainer;
			parsed.instanceNameField = hasName && nameField != nameContainer ? nameField : 0;
		}
		else if (hasName) {
			parsed.instanceName = nameField;
		}
		readOffset(table, "Instance", "ClassDescriptor", parsed.instanceClassDescriptor);
		if (!readOffset(table, "ClassDescriptor", "ClassName", parsed.classDescriptorName))
			readOffset(table, "Instance", "ClassName", parsed.classDescriptorName);
		if (!readOffset(table, "Players", "LocalPlayer", parsed.playersLocalPlayer))
			readOffset(table, "Player", "LocalPlayer", parsed.playersLocalPlayer);
		if (!readOffset(table, "Player", "Character", parsed.playerCharacter))
			readOffset(table, "Player", "ModelInstance", parsed.playerCharacter);
		readOffset(table, "Player", "Team", parsed.playerTeam);
		readOffset(table, "Humanoid", "Health", parsed.humanoidHealth);
		readOffset(table, "BasePart", "Primitive", parsed.basePartPrimitive);
		readOffset(table, "Primitive", "Size", parsed.primitiveSize);

		// Position and rotation are separate fields in RbxDumperV2 dumps. Older dumps only give
		// Movement::PrimitiveRenderPosition; then the rotation is assumed to sit right before it.
		// Either way the layout is checked against live parts before any shot.
		bool hasPosition = readOffset(table, "Primitive", "Position", parsed.primitivePosition)
			|| readOffset(table, "Movement", "PrimitiveRenderPosition", parsed.primitivePosition);
		if (!readOffset(table, "Primitive", "Rotation", parsed.primitiveRotation)
			&& !readOffset(table, "Primitive", "CFrame", parsed.primitiveRotation) && hasPosition)
			parsed.primitiveRotation = parsed.primitivePosition - 0x24;

		readOffset(table, "BasePart", "Transparency", parsed.basePartTransparency);
		readOffset(table, "BasePart", "Shape", parsed.basePartShape);
		if (!readOffset(table, "Primitive", "PrimitiveFlags", parsed.primitiveFlags))
			readOffset(table, "Primitive", "Flags", parsed.primitiveFlags);
		readOffset(table, "PrimitiveFlags", "Anchored", parsed.flagAnchored);
		readOffset(table, "PrimitiveFlags", "CanCollide", parsed.flagCanCollide);
		readOffset(table, "PrimitiveFlags", "CanQuery", parsed.flagCanQuery);

		if (root.contains("Roblox Version") && root["Roblox Version"].is_string())
			parsed.robloxVersion = root["Roblox Version"].get<std::string>();

		offsets = parsed;
		return true;
	}

	std::filesystem::path exeDirectory() {
		wchar_t buffer[MAX_PATH]{};
		GetModuleFileNameW(nullptr, buffer, MAX_PATH);
		return std::filesystem::path(buffer).parent_path();
	}
}

OffsetsLoadResult loadOffsets(const std::vector<std::string>& urls) {
	OffsetsLoadResult result;
	std::string notes;

	for (const std::string& url : urls) {
		std::string body, error;
		if (httpGet(url, body, error) && parse(body, result.offsets, error)) {
			result.offsets.source = "remote";
			result.detail = url;
			return result;
		}
		notes += url + ": " + error + "\n";
	}

	std::ifstream file(exeDirectory() / "offsets.json", std::ios::binary);
	if (file) {
		std::stringstream stream;
		stream << file.rdbuf();
		std::string error;
		if (parse(stream.str(), result.offsets, error)) {
			result.offsets.source = "local";
			result.detail = notes + "using offsets.json";
			return result;
		}
		notes += "offsets.json: " + error + "\n";
	}

	result.offsets = Offsets{};
	result.detail = notes + "using built-in dump";
	return result;
}

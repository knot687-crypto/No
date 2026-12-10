#include "config.hpp"
#include <filesystem>
#include <fstream>
#include <nlohmann/json.hpp>

using nlohmann::json;

namespace {
	std::filesystem::path configPath() {
		wchar_t buffer[MAX_PATH]{};
		GetModuleFileNameW(nullptr, buffer, MAX_PATH);
		return std::filesystem::path(buffer).parent_path() / "config.json";
	}
}

void saveSettings(const Settings& s) {
	json j = {
		{ "enabled", s.enabled }, { "activation", s.activation }, { "triggerKey", s.triggerKey },
		{ "aimPoint", s.aimPoint }, { "fireMode", s.fireMode }, { "hitboxes", s.hitboxes },
		{ "teamCheck", s.teamCheck }, { "requireFocus", s.requireFocus }, { "hitboxScale", s.hitboxScale },
		{ "maxDistance", s.maxDistance }, { "reactionMs", s.reactionMs }, { "holdMs", s.holdMs },
		{ "cooldownMs", s.cooldownMs }, { "drawHitboxes", s.drawHitboxes }, { "drawAimPoint", s.drawAimPoint },
		{ "wallCheck", s.wallCheck }, { "wallIgnoreInvisible", s.wallIgnoreInvisible },
		{ "wallIgnoreNonCollidable", s.wallIgnoreNonCollidable }, { "menuKey", s.menuKey }, { "offsetUrls", s.offsetUrls },
	};
	std::ofstream(configPath()) << j.dump(2);
}

bool loadSettings(Settings& s) {
	std::ifstream file(configPath());
	if (!file)
		return false;

	json j = json::parse(file, nullptr, false);
	if (j.is_discarded() || !j.is_object())
		return false;

	auto get = [&](const char* key, auto& value) {
		if (j.contains(key)) {
			try {
				j.at(key).get_to(value);
			}
			catch (...) {
			}
		}
	};
	get("enabled", s.enabled);
	get("activation", s.activation);
	get("triggerKey", s.triggerKey);
	get("aimPoint", s.aimPoint);
	get("fireMode", s.fireMode);
	get("hitboxes", s.hitboxes);
	get("teamCheck", s.teamCheck);
	get("requireFocus", s.requireFocus);
	get("hitboxScale", s.hitboxScale);
	get("maxDistance", s.maxDistance);
	get("reactionMs", s.reactionMs);
	get("holdMs", s.holdMs);
	get("cooldownMs", s.cooldownMs);
	get("drawHitboxes", s.drawHitboxes);
	get("drawAimPoint", s.drawAimPoint);
	get("wallCheck", s.wallCheck);
	get("wallIgnoreInvisible", s.wallIgnoreInvisible);
	get("wallIgnoreNonCollidable", s.wallIgnoreNonCollidable);
	get("menuKey", s.menuKey);
	get("offsetUrls", s.offsetUrls);
	return true;
}

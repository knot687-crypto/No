#pragma once
#include <string>
#include <vector>
#include <windows.h>

enum class Activation : int { Always, Hold, Toggle };
enum class AimPoint : int { Cursor, Center };
enum class FireMode : int { Tap, Hold };

struct Settings {
	bool enabled = true;
	int activation = static_cast<int>(Activation::Hold);
	int triggerKey = VK_XBUTTON2;
	int aimPoint = static_cast<int>(AimPoint::Cursor);
	int fireMode = static_cast<int>(FireMode::Tap);

	int hitboxes = 0b0011; // head + torso
	bool teamCheck = true;
	bool requireFocus = true;
	float hitboxScale = 1.0f;
	float maxDistance = 1000.f;

	bool wallCheck = true;
	bool wallIgnoreInvisible = true;
	bool wallIgnoreNonCollidable = false;

	int reactionMs = 0;
	int holdMs = 18;
	int cooldownMs = 60;

	bool drawHitboxes = false;
	bool drawAimPoint = false;

	int menuKey = VK_INSERT;
	std::vector<std::string> offsetUrls = { "https://projectone.lol/offsets.json" };
};

void saveSettings(const Settings& settings);
bool loadSettings(Settings& settings);

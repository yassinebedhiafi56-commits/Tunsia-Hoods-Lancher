let isDiscordVerified = false;
let discordUserId = "";

function triggerDiscordLogin() {
    if (window.AndroidLauncher) {
        window.AndroidLauncher.startDiscordAuth();
    } else {
        onDiscordAuthSuccess("9843120948120", "Aziz_TN", "https://cdn.discordapp.com/embed/avatars/0.png");
    }
}

function onDiscordAuthSuccess(id, username, avatarUrl) {
    isDiscordVerified = true;
    discordUserId = id;
    document.getElementById("discord-unlinked").classList.add("hidden");
    document.getElementById("discord-linked").classList.remove("hidden");
    document.getElementById("discord-username").innerText = username;
    document.getElementById("discord-avatar").src = avatarUrl;
    document.getElementById("error-msg").innerText = "";
}

function launchGame() {
    const fName = document.getElementById("first-name").value.trim();
    const lName = document.getElementById("last-name").value.trim();
    const errorEl = document.getElementById("error-msg");
    const acStatus = document.getElementById("ac-status");
    const playBtn = document.getElementById("btn-play");

    if (!isDiscordVerified) {
        errorEl.innerText = "Error: You must login with Discord before connecting.";
        return;
    }

    const nameRegex = /^[A-Z][a-z]{2,11}$/;
    if (!nameRegex.test(fName) || !nameRegex.test(lName)) {
        errorEl.innerText = "Invalid RP Name! Use Capitalized letters only (e.g., Karim_Toumi).";
        return;
    }

    errorEl.innerText = "";
    const fullRpName = `${fName}_${lName}`;

    playBtn.disabled = true;
    acStatus.innerHTML = `TH-Guard Anti-Cheat: <span style="color:#ffd600">SCANNING FILES...</span>`;

    if (window.AndroidLauncher) {
        window.AndroidLauncher.verifyAndConnect(fullRpName, discordUserId);
    }
}

function onAntiCheatFailed(reason) {
    const acStatus = document.getElementById("ac-status");
    const playBtn = document.getElementById("btn-play");
    acStatus.innerHTML = `TH-Guard Anti-Cheat: <span style="color:#ff5252">BLOCKED</span>`;
    document.getElementById("error-msg").innerText = "ANTI-CHEAT VIOLATION: " + reason;
    playBtn.disabled = false;
}

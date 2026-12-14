/**
 * WEREWOLF MULTIPLAYER CLIENT APPLICATION (Vanilla JS + SockJS + STOMP)
 */

const API_BASE = '/api';
let authToken = localStorage.getItem('werewolf_jwt_token') || null;
let currentUser = null;
let currentRoom = null;
let currentGameState = null;
let stompClient = null;
let werewolfSubscription = null;
let phaseTimerInterval = null;
let activeChatTab = 'public';
let selectedActionTargetId = null;
let soundEnabled = true;
let audioCtx = null;

function playSound(kind) {
    if (!soundEnabled) return;
    try {
        if (!audioCtx) {
            const Ctx = window.AudioContext || window.webkitAudioContext;
            if (!Ctx) return;
            audioCtx = new Ctx();
        }
        if (audioCtx.state === 'suspended') {
            audioCtx.resume();
        }
        const now = audioCtx.currentTime;
        const osc = audioCtx.createOscillator();
        const gain = audioCtx.createGain();
        osc.connect(gain);
        gain.connect(audioCtx.destination);

        if (kind === 'action') {
            osc.type = 'triangle';
            osc.frequency.setValueAtTime(520, now);
            osc.frequency.exponentialRampToValueAtTime(780, now + 0.09);
            gain.gain.setValueAtTime(0.08, now);
            gain.gain.exponentialRampToValueAtTime(0.001, now + 0.14);
            osc.start(now);
            osc.stop(now + 0.15);
        } else if (kind === 'gameover') {
            osc.type = 'sawtooth';
            osc.frequency.setValueAtTime(330, now);
            osc.frequency.setValueAtTime(440, now + 0.12);
            osc.frequency.setValueAtTime(554, now + 0.24);
            gain.gain.setValueAtTime(0.08, now);
            gain.gain.exponentialRampToValueAtTime(0.001, now + 0.45);
            osc.start(now);
            osc.stop(now + 0.46);
        } else {
            osc.type = 'sine';
            osc.frequency.setValueAtTime(290, now);
            osc.frequency.exponentialRampToValueAtTime(210, now + 0.25);
            gain.gain.setValueAtTime(0.09, now);
            gain.gain.exponentialRampToValueAtTime(0.001, now + 0.28);
            osc.start(now);
            osc.stop(now + 0.3);
        }
    } catch (ignored) {}
}

function toggleSound() {
    soundEnabled = !soundEnabled;
    const btn = document.getElementById('soundToggleBtn');
    if (btn) {
        btn.textContent = soundEnabled ? 'SFX: ON' : 'SFX: OFF';
    }
}

function openRulesModal() {
    document.getElementById('rulesModal').classList.remove('hidden');
}

function closeRulesModal() {
    document.getElementById('rulesModal').classList.add('hidden');
}

function escapeHtml(value) {
    if (value === null || value === undefined) return '';
    return String(value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

async function parseJsonSafe(res) {
    try {
        return await res.json();
    } catch {
        return { success: false, message: `Server returned status ${res.status}` };
    }
}

// ==========================================
// 1. INITIALIZATION & AUTHENTICATION
// ==========================================

document.addEventListener('DOMContentLoaded', () => {
    initWorldCanvas();
    if (authToken) {
        verifyAuthSession();
    } else {
        showScreen('authScreen');
    }
});

function switchAuthTab(tab) {
    const loginForm = document.getElementById('loginForm');
    const regForm = document.getElementById('registerForm');
    const tabLogin = document.getElementById('tabLoginBtn');
    const tabReg = document.getElementById('tabRegisterBtn');

    if (tab === 'login') {
        loginForm.classList.remove('hidden');
        regForm.classList.add('hidden');
        tabLogin.classList.add('active');
        tabReg.classList.remove('active');
    } else {
        loginForm.classList.add('hidden');
        regForm.classList.remove('hidden');
        tabLogin.classList.remove('active');
        tabReg.classList.add('active');
    }
}

async function handleLogin(e) {
    e.preventDefault();
    const username = document.getElementById('loginUsername').value.trim();
    const password = document.getElementById('loginPassword').value;

    try {
        const res = await fetch(`${API_BASE}/auth/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password })
        });

        const json = await parseJsonSafe(res);
        if (json.success) {
            setAuthSession(json.data.token, json.data.user);
            showToast('Signed in.');
        } else {
            showToast(json.message || 'Login failed', 'error');
        }
    } catch (err) {
        showToast('Connection error: ' + err.message, 'error');
    }
}

async function handleRegister(e) {
    e.preventDefault();
    const username = document.getElementById('regUsername').value.trim();
    const email = document.getElementById('regEmail').value.trim();
    const password = document.getElementById('regPassword').value;

    try {
        const res = await fetch(`${API_BASE}/auth/register`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, email, password })
        });

        const json = await parseJsonSafe(res);
        if (json.success) {
            setAuthSession(json.data.token, json.data.user);
            showToast('Account created! Welcome to the village.');
        } else {
            showToast(json.message || 'Registration failed', 'error');
        }
    } catch (err) {
        showToast('Connection error: ' + err.message, 'error');
    }
}

async function verifyAuthSession() {
    try {
        const res = await fetch(`${API_BASE}/auth/me`, {
            headers: { 'Authorization': `Bearer ${authToken}` }
        });
        const json = await res.json();
        if (json.success) {
            currentUser = json.data;
            updateUserNav();
            showScreen('lobbyScreen');
            loadOpenRooms();
        } else {
            logout();
        }
    } catch (err) {
        logout();
    }
}

function setAuthSession(token, user) {
    authToken = token;
    currentUser = user;
    localStorage.setItem('werewolf_jwt_token', token);
    updateUserNav();
    showScreen('lobbyScreen');
    loadOpenRooms();
}

function logout() {
    authToken = null;
    currentUser = null;
    currentRoom = null;
    currentGameState = null;
    localStorage.removeItem('werewolf_jwt_token');
    disconnectWebSocket();
    document.getElementById('userStatusBar').style.display = 'none';
    showScreen('authScreen');
}

document.getElementById('logoutBtn')?.addEventListener('click', logout);

function updateUserNav() {
    if (currentUser) {
        document.getElementById('navUsername').textContent = currentUser.username;
        document.getElementById('userStatusBar').style.display = 'flex';
    }
}

// ==========================================
// 2. LOBBY & ROOM MANAGEMENT
// ==========================================

async function loadOpenRooms() {
    const list = document.getElementById('openRoomsList');
    list.innerHTML = '<p class="loading-text">Fetching lobbies...</p>';

    try {
        const res = await fetch(`${API_BASE}/rooms`, {
            headers: { 'Authorization': `Bearer ${authToken}` }
        });
        const json = await res.json();

        if (json.success && json.data.length > 0) {
            list.innerHTML = json.data.map(room => {
                const safeCode = escapeHtml(room.roomCode);
                const safeHost = escapeHtml(room.hostUsername);
                return `
                <div class="room-item-card">
                    <div>
                        <div class="room-code-tag">${safeCode}</div>
                        <div style="font-size: 0.85rem; color: var(--color-text-muted);">
                            Host: <strong>${safeHost}</strong> (${room.currentPlayers}/${room.maxPlayers} players)
                        </div>
                    </div>
                    <button class="btn btn-sm btn-primary" onclick="joinRoomByCode('${safeCode}')">Join</button>
                </div>
            `;
            }).join('');
        } else {
            list.innerHTML = '<p class="loading-text">No active lobbies. Create one to get started!</p>';
        }
    } catch (err) {
        list.innerHTML = '<p class="loading-text">Failed to load rooms.</p>';
    }
}

async function handleCreateRoom(e) {
    e.preventDefault();
    const minPlayers = parseInt(document.getElementById('createMinPlayers').value, 10);
    const maxPlayers = parseInt(document.getElementById('createMaxPlayers').value, 10);

    try {
        const res = await fetch(`${API_BASE}/rooms`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${authToken}`
            },
            body: JSON.stringify({ minPlayers, maxPlayers })
        });

        const json = await res.json();
        if (json.success) {
            currentRoom = json.data;
            enterWaitingRoom(currentRoom);
        } else {
            showToast(json.message, 'error');
        }
    } catch (err) {
        showToast('Error creating room: ' + err.message, 'error');
    }
}

async function handleJoinByCode(e) {
    e.preventDefault();
    const code = document.getElementById('joinRoomCodeInput').value.trim().toUpperCase();
    joinRoomByCode(code);
}

async function joinRoomByCode(code) {
    try {
        const res = await fetch(`${API_BASE}/rooms/${code}/join`, {
            method: 'POST',
            headers: { 'Authorization': `Bearer ${authToken}` }
        });

        const json = await res.json();
        if (json.success) {
            currentRoom = json.data;
            enterWaitingRoom(currentRoom);
        } else {
            showToast(json.message, 'error');
        }
    } catch (err) {
        showToast('Error joining room: ' + err.message, 'error');
    }
}

function enterWaitingRoom(room) {
    resetMatchUI();
    document.getElementById('displayRoomCode').textContent = room.roomCode;
    updateWaitingRoomUI(room);
    showScreen('roomScreen');
    connectWebSocket(room.roomCode);
}

function resetMatchUI() {
    if (phaseTimerInterval) {
        clearInterval(phaseTimerInterval);
        phaseTimerInterval = null;
    }
    applyPhaseTheme('NIGHT');
    activeChatTab = 'public';
    selectedActionTargetId = null;
    const chatBox = document.getElementById('chatMessagesBox');
    if (chatBox) {
        chatBox.innerHTML = '<div class="chat-msg system-msg">Welcome to the village. Speak cautiously.</div>';
    }
    const eventLog = document.getElementById('eventLogContainer');
    if (eventLog) {
        eventLog.innerHTML = '';
    }
    const intelBox = document.getElementById('intelBox');
    if (intelBox) {
        intelBox.style.display = 'none';
    }
    const callout = document.getElementById('phaseCallout');
    if (callout) {
        callout.classList.add('hidden');
    }
    switchChatTab('public');
}

function updateWaitingRoomUI(room) {
    currentRoom = room;
    document.getElementById('roomCapacityText').textContent =
        `${room.currentPlayers} / ${room.maxPlayers} players (minimum ${room.minPlayers})`;

    const playersList = document.getElementById('lobbyPlayersList');
    const occupiedCards = room.players.map(p => {
        const initials = escapeHtml(p.username.slice(0, 2).toUpperCase());
        return `
        <div class="player-card">
            <div class="player-avatar">${initials}</div>
            <div class="player-info">
                <div class="name">
                    ${escapeHtml(p.username)}
                    ${p.host ? '<span class="host-badge">HOST</span>' : ''}
                </div>
                <div style="font-size: 0.76rem; color: var(--accent-sage);">Ready</div>
            </div>
        </div>
    `;
    });

    const emptySlots = Math.max(0, room.maxPlayers - room.players.length);
    for (let i = 0; i < emptySlots; i++) {
        occupiedCards.push(`
            <div class="player-card empty-seat">
                <div class="player-avatar">--</div>
                <div class="player-info">
                    <div class="name" style="color: var(--text-muted);">Open Slot</div>
                    <div style="font-size: 0.76rem; color: var(--text-muted);">Waiting</div>
                </div>
            </div>
        `);
    }
    playersList.innerHTML = occupiedCards.join('');

    // If current user is host, show the Start Game button
    const isHost = (room.hostUsername === currentUser.username);
    const startBtn = document.getElementById('startGameBtn');
    if (isHost) {
        startBtn.style.display = 'inline-flex';
        startBtn.disabled = (room.currentPlayers < room.minPlayers);
    } else {
        startBtn.style.display = 'none';
    }
}

async function handleStartGame() {
    if (!currentRoom) return;

    try {
        const res = await fetch(`${API_BASE}/games/${currentRoom.roomCode}/start`, {
            method: 'POST',
            headers: { 'Authorization': `Bearer ${authToken}` }
        });
        const json = await res.json();
        if (json.success) {
            currentGameState = json.data;
            enterGameArena(currentGameState);
        } else {
            showToast(json.message, 'error');
        }
    } catch (err) {
        showToast('Error starting game: ' + err.message, 'error');
    }
}

async function handleLeaveRoom() {
    if (!currentRoom) return;

    try {
        await fetch(`${API_BASE}/rooms/${currentRoom.roomCode}/leave`, {
            method: 'POST',
            headers: { 'Authorization': `Bearer ${authToken}` }
        });
    } catch (ignored) {}

    if (phaseTimerInterval) {
        clearInterval(phaseTimerInterval);
        phaseTimerInterval = null;
    }
    applyPhaseTheme('NIGHT');
    disconnectWebSocket();
    currentRoom = null;
    currentGameState = null;
    showScreen('lobbyScreen');
    loadOpenRooms();
}

function copyRoomCode() {
    if (currentRoom) {
        navigator.clipboard.writeText(currentRoom.roomCode);
        showToast('Room code copied.');
    }
}

// ==========================================
// 3. WEBSOCKET & STOMP REAL-TIME ENGINE
// ==========================================

function connectWebSocket(roomCode) {
    disconnectWebSocket();

    const socket = new SockJS('/ws');
    stompClient = Stomp.over(socket);
    stompClient.debug = null; // Quiet console in production

    const headers = { 'Authorization': `Bearer ${authToken}` };

    stompClient.connect(headers, () => {
        // 1. Subscribe to Public Game Events
        stompClient.subscribe(`/topic/game/${roomCode}/events`, (msg) => {
            const event = JSON.parse(msg.body);
            handleIncomingEvent(event);
        });

        // 2. Subscribe to Phase Changes
        stompClient.subscribe(`/topic/game/${roomCode}/phase`, (msg) => {
            const event = JSON.parse(msg.body);
            handlePhaseChange(event);
        });

        // 3. Subscribe to Public Chat
        stompClient.subscribe(`/topic/game/${roomCode}/chat`, (msg) => {
            const chat = JSON.parse(msg.body);
            appendChatMessage(chat, false);
        });

        // 4. Subscribe to Private Queue (role assignment, detective reports, errors)
        stompClient.subscribe(`/user/queue/private`, (msg) => {
            const privateEvent = JSON.parse(msg.body);
            handlePrivateEvent(privateEvent);
        });

        // If already in a game as a werewolf (e.g., reconnect), subscribe to werewolf channel
        if (currentGameState?.myInfo?.role === 'WEREWOLF') {
            subscribeToWerewolfChannel(roomCode);
        }

    }, (err) => {
        console.error('WebSocket connection error:', err);
    });
}

function subscribeToWerewolfChannel(roomCode) {
    if (!stompClient || !stompClient.connected || werewolfSubscription) return;
    werewolfSubscription = stompClient.subscribe(`/topic/game/${roomCode}/werewolves`, (msg) => {
        const event = JSON.parse(msg.body);
        if (event.eventType === 'WEREWOLF_CHAT') {
            appendChatMessage(event.payload, true);
        } else {
            appendEventLog(`Pack: ${event.message}`);
        }
    });
}

function disconnectWebSocket() {
    if (werewolfSubscription) {
        try {
            werewolfSubscription.unsubscribe();
        } catch (ignored) {}
        werewolfSubscription = null;
    }
    if (stompClient && stompClient.connected) {
        stompClient.disconnect();
    }
    stompClient = null;
}

function handleIncomingEvent(event) {
    appendEventLog(`[${event.eventType}] ${event.message}`);

    // Refresh state if player joins/leaves
    if (event.eventType === 'PLAYER_JOINED' || event.eventType === 'PLAYER_LEFT') {
        if (event.payload && event.payload.players) {
            updateWaitingRoomUI(event.payload);
        } else if (currentRoom) {
            fetchRoomState(currentRoom.roomCode);
        }
    }

    if ((event.eventType === 'NIGHT_RESOLVED' || event.eventType === 'VOTE_RESOLVED') && currentRoom) {
        fetchGameState(currentRoom.roomCode);
    }
}

function handlePhaseChange(event) {
    appendEventLog(event.message);
    playSound('phase');

    if (event.eventType === 'GAME_OVER') {
        if (phaseTimerInterval) {
            clearInterval(phaseTimerInterval);
            phaseTimerInterval = null;
        }
        if (currentRoom) {
            fetchGameState(currentRoom.roomCode);
        }
        showGameOverModal(event.payload?.winner || 'UNKNOWN');
        return;
    }

    if (currentRoom) {
        fetchGameState(currentRoom.roomCode);
    }

    const duration = event.payload?.durationSeconds || 30;
    startVisualCountdown(duration);
}

function handlePrivateEvent(event) {
    if (event.eventType === 'ROLE_ASSIGNED' && event.payload) {
        currentGameState = event.payload;
        enterGameArena(currentGameState);
    } else if (event.eventType === 'INVESTIGATION_RESULT') {
        const intelBox = document.getElementById('intelBox');
        intelBox.style.display = 'block';
        document.getElementById('intelContent').innerHTML = `
            <strong>Detective Finding:</strong><br>
            ${escapeHtml(event.message)}
        `;
        showToast(event.message);
    } else if (event.eventType === 'PROTECTION_CONFIRMED') {
        showToast(event.message);
    } else if (event.eventType === 'ERROR' || event.eventType === 'ACTION_ERROR') {
        showToast(event.message, 'error');
    }
}

async function fetchRoomState(roomCode) {
    try {
        const res = await fetch(`${API_BASE}/rooms/${roomCode}`, {
            headers: { 'Authorization': `Bearer ${authToken}` }
        });
        const json = await res.json();
        if (json.success) {
            updateWaitingRoomUI(json.data);
        }
    } catch (ignored) {}
}

async function fetchGameState(roomCode) {
    try {
        const res = await fetch(`${API_BASE}/games/${roomCode}`, {
            headers: { 'Authorization': `Bearer ${authToken}` }
        });
        const json = await res.json();
        if (json.success) {
            currentGameState = json.data;
            enterGameArena(currentGameState);
        }
    } catch (ignored) {}
}

// ==========================================
// 4. ACTIVE GAME ARENA UI & ACTIONS
// ==========================================

function applyPhaseTheme(phase) {
    const body = document.body;
    body.classList.remove('theme-night', 'theme-day', 'theme-voting', 'theme-gameover');
    const emblem = document.getElementById('phaseEmblem');

    if (phase === 'DAY_DISCUSSION') {
        body.classList.add('theme-day');
        if (emblem) emblem.textContent = 'DAY';
    } else if (phase === 'DAY_VOTING') {
        body.classList.add('theme-voting');
        if (emblem) emblem.textContent = 'VOTE';
    } else if (phase === 'GAME_OVER') {
        body.classList.add('theme-gameover');
        if (emblem) emblem.textContent = 'END';
    } else {
        body.classList.add('theme-night');
        if (emblem) emblem.textContent = 'NIGHT';
    }
}

function enterGameArena(state) {
    currentGameState = state;
    showScreen('gameScreen');
    applyPhaseTheme(state.currentPhase);

    // 1. Update Round & Phase Title
    document.getElementById('gameRoundTag').textContent = `ROUND ${state.roundNumber}`;
    document.getElementById('gamePhaseTitle').textContent = formatPhaseName(state.currentPhase);
    document.getElementById('gamePhaseDesc').textContent = getPhaseDescription(state.currentPhase);

    // Show latest Herald summary in HUD
    const callout = document.getElementById('phaseCallout');
    const calloutText = document.getElementById('phaseCalloutText');
    const latestSummary = (state.currentPhase === 'NIGHT' || state.currentPhase === 'GAME_OVER')
        ? (state.voteSummary || state.nightSummary)
        : (state.nightSummary || state.voteSummary);
    if (latestSummary) {
        calloutText.textContent = latestSummary;
        callout.classList.remove('hidden');
    } else {
        callout.classList.add('hidden');
    }

    // 2. Update Secret Role Card
    const myRole = state.myInfo?.role || 'VILLAGER';
    const roleCard = document.getElementById('myRoleCard');
    roleCard.classList.remove('role-theme-werewolf', 'role-theme-doctor', 'role-theme-detective', 'role-theme-villager');
    roleCard.classList.add(`role-theme-${myRole.toLowerCase()}`);

    document.getElementById('myRoleBadge').textContent = myRole;
    document.getElementById('myRoleName').textContent = myRole;
    document.getElementById('myRoleDesc').textContent = state.myInfo?.roleDescription || '';

    // Show Werewolf Pack if applicable & subscribe to private werewolf channel
    const packBox = document.getElementById('werewolfTeammatesBox');
    const chatTabs = document.getElementById('chatTabsContainer');
    if (myRole === 'WEREWOLF') {
        if (currentRoom) {
            subscribeToWerewolfChannel(currentRoom.roomCode);
        }
        chatTabs.style.display = 'flex';
        if (state.myInfo?.fellowWerewolves?.length > 0) {
            packBox.style.display = 'block';
            document.getElementById('fellowWerewolvesList').textContent = state.myInfo.fellowWerewolves.join(', ');
        } else {
            packBox.style.display = 'none';
        }
    } else {
        packBox.style.display = 'none';
        chatTabs.style.display = 'none';
    }

    // Sync countdown from server phaseEndTime if no timer is active
    if (state.phaseEndTime && state.currentPhase !== 'GAME_OVER' && !phaseTimerInterval) {
        const remaining = Math.max(1, Math.round((new Date(state.phaseEndTime).getTime() - Date.now()) / 1000));
        startVisualCountdown(remaining);
    }

    // 3. Render Living Players Roster
    const aliveCount = state.players.filter(p => p.alive).length;
    const aliveCounter = document.getElementById('aliveCounter');
    if (aliveCounter) {
        aliveCounter.textContent = `${aliveCount} / ${state.players.length} Alive`;
    }

    const playersList = document.getElementById('gameLivingPlayersList');
    playersList.innerHTML = state.players.map(p => {
        const isMe = currentUser && p.username === currentUser.username;
        const initials = escapeHtml(p.username.slice(0, 2).toUpperCase());
        return `
        <div class="game-player-badge ${!p.alive ? 'eliminated' : ''} ${isMe ? 'is-me' : ''}">
            <div class="avatar">${p.alive ? initials : 'X'}</div>
            <div style="font-weight: 600; font-size: 0.88rem;">
                ${escapeHtml(p.username)}${isMe ? ' <span style="color: var(--accent-brass); font-size: 0.74rem;">(You)</span>' : ''}
            </div>
            <div class="status-chip ${p.alive ? 'alive' : 'dead'}">
                ${p.alive ? (p.revealedRole ? escapeHtml(p.revealedRole) : 'Alive') : escapeHtml(p.revealedRole || 'Eliminated')}
            </div>
        </div>
    `;
    }).join('');

    // 4. Render Action Targets
    renderActionPanel(state);
}

function renderActionPanel(state) {
    const actionPanel = document.getElementById('actionPanel');
    const title = document.getElementById('actionPanelTitle');
    const desc = document.getElementById('actionPanelDesc');
    const targetsList = document.getElementById('actionTargetsList');

    targetsList.innerHTML = '';
    selectedActionTargetId = null;

    const myRole = state.myInfo?.role;
    const isAlive = state.myInfo?.alive;

    if (!isAlive) {
        actionPanel.style.opacity = '0.5';
        title.textContent = 'Eliminated';
        desc.textContent = 'Eliminated players cannot perform actions.';
        return;
    }

    actionPanel.style.opacity = '1';

    if (state.currentPhase === 'NIGHT') {
        if (myRole === 'WEREWOLF') {
            title.textContent = 'Select Target';
            desc.textContent = 'Choose a non-werewolf player to eliminate tonight:';
            const fellowWerewolves = state.myInfo?.fellowWerewolves || [];
            renderTargetButtons(
                state.players.filter(p => p.alive && p.userId !== currentUser.id && !fellowWerewolves.includes(p.username)),
                'KILL_VOTE'
            );
        } else if (myRole === 'DOCTOR') {
            title.textContent = 'Protect Player';
            desc.textContent = 'Choose a player to shield tonight:';
            renderTargetButtons(state.players.filter(p => p.alive), 'PROTECT');
        } else if (myRole === 'DETECTIVE') {
            title.textContent = 'Investigate Player';
            desc.textContent = 'Choose a player to inspect tonight:';
            renderTargetButtons(state.players.filter(p => p.alive && p.userId !== currentUser.id), 'INVESTIGATE');
        } else {
            title.textContent = 'Night Phase';
            desc.textContent = 'Wait for the night phase to conclude.';
        }
    } else if (state.currentPhase === 'DAY_VOTING') {
        title.textContent = 'Vote to Eliminate';
        desc.textContent = 'Cast your vote for a suspect:';
        renderTargetButtons(state.players.filter(p => p.alive && p.userId !== currentUser.id), 'DAY_VOTE');
    } else {
        title.textContent = 'Discussion';
        desc.textContent = 'Debate in chat before voting begins.';
    }
}

function renderTargetButtons(availableTargets, actionType) {
    const list = document.getElementById('actionTargetsList');
    list.innerHTML = availableTargets.map(t => `
        <button class="target-btn" onclick="submitAction('${actionType}', ${t.userId}, this)">
            <span>${escapeHtml(t.username)}</span>
            <span style="font-size: 0.78rem; color: var(--accent-brass);">Select</span>
        </button>
    `).join('');
}

function submitAction(actionType, targetUserId, btnElement) {
    // Visual selection
    document.querySelectorAll('.target-btn').forEach(b => b.classList.remove('selected'));
    btnElement.classList.add('selected');
    selectedActionTargetId = targetUserId;

    if (stompClient && stompClient.connected && currentRoom) {
        stompClient.send(`/app/game/${currentRoom.roomCode}/action`, {}, JSON.stringify({
            actionType: actionType,
            targetUserId: targetUserId
        }));
        playSound('action');
        showToast(`Action ${actionType} locked in!`);
    }
}

function handleSendChat(e) {
    e.preventDefault();
    const input = document.getElementById('chatInput');
    const content = input.value.trim();
    if (!content || !stompClient || !currentRoom) return;

    stompClient.send(`/app/chat/${currentRoom.roomCode}`, {}, JSON.stringify({
        content: content,
        werewolfOnly: (activeChatTab === 'werewolf')
    }));

    input.value = '';
}

function switchChatTab(tab) {
    activeChatTab = tab;
    document.getElementById('publicChatTabBtn').classList.toggle('active', tab === 'public');
    document.getElementById('werewolfChatTabBtn').classList.toggle('active', tab === 'werewolf');
}

function appendChatMessage(chat, isWerewolfChannel) {
    const box = document.getElementById('chatMessagesBox');
    const msgEl = document.createElement('div');
    msgEl.className = `chat-msg ${isWerewolfChannel ? 'werewolf-msg' : ''}`;
    msgEl.innerHTML = `<span class="sender">[${escapeHtml(chat.sender)}]:</span> ${escapeHtml(chat.content)}`;
    box.appendChild(msgEl);
    box.scrollTop = box.scrollHeight;
}

function appendEventLog(text) {
    const list = document.getElementById('eventLogContainer');
    const item = document.createElement('div');
    item.className = 'event-log-item';
    item.textContent = `${new Date().toLocaleTimeString()} — ${text}`;
    list.prepend(item);
}

// ==========================================
// 5. VISUAL TIMER & GAME OVER MODAL
// ==========================================

function startVisualCountdown(durationSeconds) {
    if (phaseTimerInterval) clearInterval(phaseTimerInterval);

    let remaining = durationSeconds;
    const total = Math.max(1, durationSeconds);
    const circumference = 169.65;
    const timerValue = document.getElementById('gameTimerValue');
    const timerBar = document.getElementById('gameTimerBar');
    const timerRing = document.getElementById('gameTimerRing');
    const timerHud = document.getElementById('timerHud');

    const updateDisplay = () => {
        const clamped = Math.max(0, remaining);
        const ratio = clamped / total;
        timerValue.textContent = `${clamped}s`;
        timerBar.style.width = `${ratio * 100}%`;
        if (timerRing) {
            timerRing.style.strokeDashoffset = `${circumference * (1 - ratio)}`;
        }
        if (timerHud) {
            timerHud.classList.toggle('urgent', clamped > 0 && clamped <= 10);
        }
    };

    updateDisplay();

    phaseTimerInterval = setInterval(() => {
        remaining--;
        if (remaining <= 0) {
            clearInterval(phaseTimerInterval);
            phaseTimerInterval = null;
        }
        updateDisplay();
    }, 1000);
}

function showGameOverModal(winner) {
    playSound('gameover');
    applyPhaseTheme('GAME_OVER');
    const modal = document.getElementById('gameOverModal');
    const title = document.getElementById('winnerTitle');
    const desc = document.getElementById('winnerDesc');

    if (winner === 'WEREWOLVES') {
        title.textContent = 'DEFEAT // WEREWOLVES WIN';
        desc.textContent = 'The pack has overrun the village.';
    } else {
        title.textContent = 'BOOYAH! VILLAGERS WIN';
        desc.textContent = 'All werewolves have been eliminated.';
    }

    modal.classList.remove('hidden');
}

function returnToLobby() {
    document.getElementById('gameOverModal').classList.add('hidden');
    handleLeaveRoom();
}

async function openLeaderboard() {
    const modal = document.getElementById('leaderboardModal');
    const tbody = document.getElementById('leaderboardBody');
    modal.classList.remove('hidden');
    tbody.innerHTML = '<tr><td colspan="5" style="text-align: center;">Fetching statistics...</td></tr>';

    try {
        const res = await fetch(`${API_BASE}/leaderboard`, {
            headers: { 'Authorization': `Bearer ${authToken}` }
        });
        const json = await res.json();
        if (json.success && json.data.length > 0) {
            tbody.innerHTML = json.data.map(e => `
                <tr>
                    <td class="rank-badge-${e.rank}">#${e.rank}</td>
                    <td style="font-weight: 600;">${escapeHtml(e.username)}</td>
                    <td style="color: var(--color-accent-gold); font-weight: 700;">${e.gamesWon}</td>
                    <td>${e.gamesPlayed}</td>
                    <td>${e.winRate}%</td>
                </tr>
            `).join('');
        } else {
            tbody.innerHTML = '<tr><td colspan="5" style="text-align: center;">No matches recorded yet.</td></tr>';
        }
    } catch (err) {
        tbody.innerHTML = '<tr><td colspan="5" style="text-align: center;">Failed to load leaderboard.</td></tr>';
    }
}

function closeLeaderboard() {
    document.getElementById('leaderboardModal').classList.add('hidden');
}

// ==========================================
// 6. UI UTILITIES
// ==========================================

function showScreen(screenId) {
    document.querySelectorAll('.screen').forEach(s => {
        s.classList.remove('active');
        s.classList.add('hidden');
    });
    const target = document.getElementById(screenId);
    if (target) {
        target.classList.remove('hidden');
        target.classList.add('active');
    }
}

function showToast(message, type = 'info') {
    const toast = document.getElementById('toast');
    toast.textContent = message;
    toast.style.borderColor = (type === 'error') ? 'var(--accent-crimson)' : 'var(--accent-sage)';
    toast.classList.remove('hidden');

    setTimeout(() => {
        toast.classList.add('hidden');
    }, 3500);
}

function formatPhaseName(phase) {
    switch (phase) {
        case 'NIGHT': return 'Night Phase';
        case 'DAY_DISCUSSION': return 'Day Discussion';
        case 'DAY_VOTING': return 'Day Voting';
        case 'GAME_OVER': return 'Game Over';
        default: return phase;
    }
}

function getPhaseDescription(phase) {
    switch (phase) {
        case 'NIGHT': return 'Special roles submit their night actions in secret.';
        case 'DAY_DISCUSSION': return 'Discuss the night outcome and share suspicions.';
        case 'DAY_VOTING': return 'Vote to banish a suspected werewolf.';
        default: return '';
    }
}

// ==========================================
// 7. LIVE FIRE EMBERS & SPARKS OVERLAY CANVAS
// ==========================================

function initWorldCanvas() {
    const canvas = document.getElementById('worldCanvas');
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const prefersReducedMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (prefersReducedMotion) return;

    let width = 0;
    let height = 0;
    const sparks = [];

    function resize() {
        const dpr = Math.min(window.devicePixelRatio || 1, 2);
        width = window.innerWidth;
        height = window.innerHeight;
        canvas.width = Math.floor(width * dpr);
        canvas.height = Math.floor(height * dpr);
        ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    }

    resize();
    window.addEventListener('resize', resize);

    function spawnSpark(randomAnywhere = false) {
        const fromMouth = !randomAnywhere && Math.random() < 0.7;
        const startX = fromMouth
            ? width * (0.28 + Math.random() * 0.16)
            : Math.random() * width * 0.9;
        const startY = fromMouth
            ? height * (0.42 + Math.random() * 0.24)
            : height * (0.55 + Math.random() * 0.45);

        sparks.push({
            x: startX,
            y: startY,
            vx: fromMouth ? (2.2 + Math.random() * 4.5) : ((Math.random() - 0.3) * 1.4),
            vy: fromMouth ? (1.2 + Math.random() * 2.8) * (Math.random() < 0.35 ? -1 : 0.7) : -(0.7 + Math.random() * 1.8),
            size: 1.2 + Math.random() * 2.8,
            life: 0,
            maxLife: 65 + Math.random() * 90,
            hue: Math.random() < 0.45 ? 42 : 18
        });
    }

    for (let i = 0; i < 45; i++) {
        spawnSpark(true);
    }

    let time = 0;
    function frame() {
        time += 0.016;
        ctx.clearRect(0, 0, width, height);

        if (sparks.length < 75 && Math.random() < 0.65) {
            spawnSpark(false);
        }

        ctx.save();
        ctx.globalCompositeOperation = 'lighter';

        for (let i = sparks.length - 1; i >= 0; i--) {
            const s = sparks[i];
            s.x += s.vx + Math.sin(time * 4 + i) * 0.35;
            s.y += s.vy;
            s.vy -= 0.012;
            s.vx *= 0.996;
            s.life++;

            const progress = s.life / s.maxLife;
            if (progress >= 1 || s.x > width + 30 || s.y < -30 || s.y > height + 30) {
                sparks.splice(i, 1);
                continue;
            }

            const alpha = Math.sin(progress * Math.PI) * 0.85;
            const r = s.size * (1 - progress * 0.4);
            const g = ctx.createRadialGradient(s.x, s.y, 0, s.x, s.y, r * 2.6);
            g.addColorStop(0, `hsla(${s.hue}, 100%, 72%, ${alpha})`);
            g.addColorStop(0.5, `hsla(${s.hue - 10}, 100%, 55%, ${alpha * 0.55})`);
            g.addColorStop(1, 'rgba(255, 80, 0, 0)');
            ctx.fillStyle = g;
            ctx.beginPath();
            ctx.arc(s.x, s.y, r * 2.6, 0, Math.PI * 2);
            ctx.fill();
        }

        ctx.restore();
        requestAnimationFrame(frame);
    }

    frame();
}

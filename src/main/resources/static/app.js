/**
 * WEREWOLF MULTIPLAYER CLIENT APPLICATION (Vanilla JS + SockJS + STOMP)
 */

const API_BASE = '/api';
let authToken = localStorage.getItem('werewolf_jwt_token') || null;
let currentUser = null;
let currentRoom = null;
let currentGameState = null;
let stompClient = null;
let phaseTimerInterval = null;
let activeChatTab = 'public';
let selectedActionTargetId = null;

// ==========================================
// 1. INITIALIZATION & AUTHENTICATION
// ==========================================

document.addEventListener('DOMContentLoaded', () => {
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

        const json = await res.json();
        if (json.success) {
            setAuthSession(json.data.token, json.data.user);
            showToast('Logged in successfully! 🐺');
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

        const json = await res.json();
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
            list.innerHTML = json.data.map(room => `
                <div class="room-item-card">
                    <div>
                        <div class="room-code-tag">${room.roomCode}</div>
                        <div style="font-size: 0.85rem; color: var(--color-text-muted);">
                            Host: <strong>${room.hostUsername}</strong> (${room.currentPlayers}/${room.maxPlayers} players)
                        </div>
                    </div>
                    <button class="btn btn-sm btn-primary" onclick="joinRoomByCode('${room.roomCode}')">Join</button>
                </div>
            `).join('');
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
    document.getElementById('displayRoomCode').textContent = room.roomCode;
    updateWaitingRoomUI(room);
    showScreen('roomScreen');
    connectWebSocket(room.roomCode);
}

function updateWaitingRoomUI(room) {
    currentRoom = room;
    document.getElementById('roomCapacityText').textContent =
        `Players joined: ${room.currentPlayers} / ${room.maxPlayers} (Min required: ${room.minPlayers})`;

    const playersList = document.getElementById('lobbyPlayersList');
    playersList.innerHTML = room.players.map(p => `
        <div class="player-card">
            <div class="player-avatar">👤</div>
            <div class="player-info">
                <div class="name">
                    ${p.username}
                    ${p.host ? '<span class="host-badge">HOST</span>' : ''}
                </div>
                <div style="font-size: 0.75rem; color: var(--color-accent-emerald);">Ready in lobby</div>
            </div>
        </div>
    `).join('');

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

    disconnectWebSocket();
    currentRoom = null;
    currentGameState = null;
    showScreen('lobbyScreen');
    loadOpenRooms();
}

function copyRoomCode() {
    if (currentRoom) {
        navigator.clipboard.writeText(currentRoom.roomCode);
        showToast('Room code copied to clipboard! 📋');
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

        // 4. Subscribe to Werewolf-Only Channel
        stompClient.subscribe(`/topic/game/${roomCode}/werewolves`, (msg) => {
            const event = JSON.parse(msg.body);
            if (event.eventType === 'WEREWOLF_CHAT') {
                appendChatMessage(event.payload, true);
            } else {
                appendEventLog(`🐺 Werewolf update: ${event.message}`);
            }
        });

        // 5. Subscribe to Private Queue
        stompClient.subscribe(`/user/queue/private`, (msg) => {
            const privateEvent = JSON.parse(msg.body);
            handlePrivateEvent(privateEvent);
        });

    }, (err) => {
        console.error('WebSocket connection error:', err);
    });
}

function disconnectWebSocket() {
    if (stompClient && stompClient.connected) {
        stompClient.disconnect();
    }
    stompClient = null;
}

function handleIncomingEvent(event) {
    appendEventLog(`[${event.eventType}] ${event.message}`);

    // Refresh state if player joins/leaves
    if (event.eventType === 'PLAYER_JOINED' || event.eventType === 'PLAYER_LEFT') {
        if (currentRoom) {
            fetchRoomState(currentRoom.roomCode);
        }
    }

    if (event.eventType === 'NIGHT_RESOLVED' || event.eventType === 'VOTE_RESOLVED') {
        fetchGameState(currentRoom.roomCode);
    }
}

function handlePhaseChange(event) {
    appendEventLog(`🔔 ${event.message}`);

    if (event.eventType === 'GAME_OVER') {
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
    if (event.eventType === 'INVESTIGATION_RESULT') {
        const intelBox = document.getElementById('intelBox');
        intelBox.style.display = 'block';
        document.getElementById('intelContent').innerHTML = `
            <strong>Detective Finding:</strong><br>
            ${event.message}
        `;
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

function enterGameArena(state) {
    currentGameState = state;
    showScreen('gameScreen');

    // 1. Update Round & Phase Title
    document.getElementById('gameRoundTag').textContent = `ROUND ${state.roundNumber}`;
    document.getElementById('gamePhaseTitle').textContent = formatPhaseName(state.currentPhase);
    document.getElementById('gamePhaseDesc').textContent = getPhaseDescription(state.currentPhase);

    // 2. Update Secret Role Card
    const myRole = state.myInfo?.role || 'VILLAGER';
    const roleBadge = document.getElementById('myRoleBadge');
    roleBadge.textContent = `${getRoleEmoji(myRole)} ${myRole}`;
    document.getElementById('myRoleName').textContent = myRole;
    document.getElementById('myRoleDesc').textContent = state.myInfo?.roleDescription || '';

    // Show Werewolf Pack if applicable
    const packBox = document.getElementById('werewolfTeammatesBox');
    const chatTabs = document.getElementById('chatTabsContainer');
    if (myRole === 'WEREWOLF' && state.myInfo?.fellowWerewolves?.length > 0) {
        packBox.style.display = 'block';
        document.getElementById('fellowWerewolvesList').textContent = state.myInfo.fellowWerewolves.join(', ');
        chatTabs.style.display = 'flex';
    } else {
        packBox.style.display = 'none';
        chatTabs.style.display = 'none';
    }

    // 3. Render Living Players
    const playersList = document.getElementById('gameLivingPlayersList');
    playersList.innerHTML = state.players.map(p => `
        <div class="game-player-badge ${!p.alive ? 'eliminated' : ''}">
            <div class="avatar">${p.alive ? '👤' : '💀'}</div>
            <div style="font-weight: 600; font-size: 0.9rem;">${p.username}</div>
            <div style="font-size: 0.75rem; color: ${p.alive ? 'var(--color-accent-emerald)' : 'var(--color-text-muted)'};">
                ${p.alive ? 'Alive' : `Dead (${p.revealedRole || 'Eliminated'})`}
            </div>
        </div>
    `).join('');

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
        title.textContent = '💀 You are Eliminated';
        desc.textContent = 'You cannot take actions during the game.';
        return;
    }

    actionPanel.style.opacity = '1';

    if (state.currentPhase === 'NIGHT') {
        if (myRole === 'WEREWOLF') {
            title.textContent = '🐺 Choose Victim to Kill';
            desc.textContent = 'Vote for a non-werewolf player:';
            renderTargetButtons(state.players.filter(p => p.alive && p.userId !== currentUser.id), 'KILL_VOTE');
        } else if (myRole === 'DOCTOR') {
            title.textContent = '🩺 Choose Player to Protect';
            desc.textContent = 'Select anyone to shield from werewolf attacks tonight:';
            renderTargetButtons(state.players.filter(p => p.alive), 'PROTECT');
        } else if (myRole === 'DETECTIVE') {
            title.textContent = '🕵️‍♂️ Choose Player to Investigate';
            desc.textContent = 'Select a player to reveal if they are a Werewolf:';
            renderTargetButtons(state.players.filter(p => p.alive && p.userId !== currentUser.id), 'INVESTIGATE');
        } else {
            title.textContent = '🌙 Sleep Tight';
            desc.textContent = 'Villagers sleep peacefully during the night. Await the morning sun.';
        }
    } else if (state.currentPhase === 'DAY_VOTING') {
        title.textContent = '⚖️ Vote to Execute a Suspect';
        desc.textContent = 'Cast your vote for the player you suspect is a Werewolf:';
        renderTargetButtons(state.players.filter(p => p.alive && p.userId !== currentUser.id), 'DAY_VOTE');
    } else {
        title.textContent = '🗣️ Daytime Discussion';
        desc.textContent = 'Discuss with fellow villagers in chat before voting opens.';
    }
}

function renderTargetButtons(availableTargets, actionType) {
    const list = document.getElementById('actionTargetsList');
    list.innerHTML = availableTargets.map(t => `
        <button class="target-btn" onclick="submitAction('${actionType}', ${t.userId}, this)">
            <span>${t.username}</span>
            <span style="font-size: 0.8rem; color: var(--color-accent-moon);">Select</span>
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
        showToast(`Action ${actionType} submitted!`);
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
    msgEl.innerHTML = `<span class="sender">[${chat.sender}]:</span> ${chat.content}`;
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
    const timerValue = document.getElementById('gameTimerValue');
    const timerBar = document.getElementById('gameTimerBar');

    timerValue.textContent = `${remaining}s`;
    timerBar.style.width = '100%';

    phaseTimerInterval = setInterval(() => {
        remaining--;
        if (remaining <= 0) {
            clearInterval(phaseTimerInterval);
            timerValue.textContent = '0s';
            timerBar.style.width = '0%';
        } else {
            timerValue.textContent = `${remaining}s`;
            const pct = (remaining / durationSeconds) * 100;
            timerBar.style.width = `${pct}%`;
        }
    }, 1000);
}

function showGameOverModal(winner) {
    const modal = document.getElementById('gameOverModal');
    const title = document.getElementById('winnerTitle');
    const desc = document.getElementById('winnerDesc');
    const emoji = document.getElementById('winnerEmoji');

    if (winner === 'WEREWOLVES') {
        emoji.textContent = '🐺';
        title.textContent = 'WEREWOLVES WIN!';
        desc.textContent = 'The werewolves have overrun the village. Darkness reigns.';
    } else {
        emoji.textContent = '🏆';
        title.textContent = 'VILLAGERS WIN!';
        desc.textContent = 'Every werewolf was tracked down and brought to justice!';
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
                    <td style="font-weight: 600;">${e.username}</td>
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
    toast.style.borderColor = (type === 'error') ? 'var(--color-accent-blood)' : 'var(--color-accent-emerald)';
    toast.classList.remove('hidden');

    setTimeout(() => {
        toast.classList.add('hidden');
    }, 3500);
}

function formatPhaseName(phase) {
    switch (phase) {
        case 'NIGHT': return '🌙 NIGHT PHASE';
        case 'DAY_DISCUSSION': return '☀️ DAY DISCUSSION';
        case 'DAY_VOTING': return '⚖️ DAY VOTING';
        case 'GAME_OVER': return '🏁 GAME OVER';
        default: return phase;
    }
}

function getPhaseDescription(phase) {
    switch (phase) {
        case 'NIGHT': return 'The village is asleep. Special roles perform their secret abilities.';
        case 'DAY_DISCUSSION': return 'Morning has broken. Discuss the night events and share theories.';
        case 'DAY_VOTING': return 'Voting is now OPEN. Cast your vote to eliminate a suspect!';
        default: return '';
    }
}

function getRoleEmoji(role) {
    switch (role) {
        case 'WEREWOLF': return '🐺';
        case 'DOCTOR': return '🩺';
        case 'DETECTIVE': return '🕵️‍♂️';
        default: return '🧑‍🌾';
    }
}

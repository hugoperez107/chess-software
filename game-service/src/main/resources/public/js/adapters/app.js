import { createHttpChessAdapter } from './httpAdapter.js';
import { createChessService } from '../application/chessService.js';

const API_BASE = 'http://localhost:8080';
const chessService = createChessService(createHttpChessAdapter(API_BASE));
const INITIAL_FEN = 'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1';
const PIECES = {
    P: '♙', N: '♘', B: '♗', R: '♖', Q: '♕', K: '♔',
    p: '♟', n: '♞', b: '♝', r: '♜', q: '♛', k: '♚'
};

const spectatorClientId = `sp-${Math.random().toString(36).slice(2, 10)}`;
const shownReactionIds = new Set();
const playerReactionTimers = {};

let selectedMinutes = 10;
let currentRoomId = null;
let activePlayerName = null;
let currentWhitePlayer = null;
let currentBlackPlayer = null;
let playerColor = 'white';
let selectedSquare = null;
let pendingPromotion = null;
let pendingJoinRoomId = null;
let currentFen = INITIAL_FEN;
let isWaiting = false;
let isSpectator = false;
let gameOver = false;
let pollTimer = null;
let clockTimer = null;
let roomsPollTimer = null;

let whiteTimeMs = selectedMinutes * 60_000;
let blackTimeMs = selectedMinutes * 60_000;
let lastSyncAt = Date.now();
let currentTurn = 'w';

window.addEventListener('pagehide', () => {
    if (currentRoomId && isWaiting && !isSpectator) {
        chessService.leaveRoomOnExit(currentRoomId);
    }
});

document.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && pendingJoinRoomId) {
        confirmJoinFromModal();
    } else if (e.key === 'Escape' && pendingJoinRoomId) {
        closeJoinModal();
    }
});

function selectMode(min) {
    selectedMinutes = min;
    whiteTimeMs = min * 60_000;
    blackTimeMs = min * 60_000;
    document.querySelectorAll('.mode-btn').forEach(btn => {
        btn.classList.toggle('active', Number(btn.dataset.min) === min);
    });
    updateTimersUI();
}

function showView(viewId) {
    document.getElementById('menuView').classList.add('hidden');
    document.getElementById('waitingView').classList.add('hidden');
    document.getElementById('gameView').classList.add('hidden');
    document.getElementById(viewId).classList.remove('hidden');

    const inMenu = viewId === 'menuView';
    const inGame = viewId === 'gameView';
    document.getElementById('modePanel').classList.toggle('hidden', !inMenu);
    document.getElementById('reactionPanel').classList.toggle('hidden', !inGame);
    document.getElementById('opponentBar').classList.toggle('hidden', !inGame);
    document.getElementById('selfBar').classList.toggle('hidden', !inGame);
}

function formatTime(ms) {
    const totalSec = Math.max(0, Math.ceil(ms / 1000));
    const m = Math.floor(totalSec / 60);
    const s = totalSec % 60;
    return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

function escapeHtml(str) {
    return String(str).replace(/[&<>"']/g, ch => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[ch]));
}

function updateSpectatorBadge(count) {
    const badge = document.getElementById('spectatorBadge');
    const countEl = document.getElementById('spectatorCount');
    if (!badge || !countEl) return;
    countEl.textContent = String(count);
    badge.classList.toggle('hidden', count <= 0);
}

function updateTimersUI() {
    let w = whiteTimeMs;
    let b = blackTimeMs;
    if (!gameOver && !isWaiting && currentRoomId) {
        const elapsed = Date.now() - lastSyncAt;
        if (currentTurn === 'w') w = Math.max(0, w - elapsed);
        else b = Math.max(0, b - elapsed);
    }

    const selfMs = playerColor === 'white' ? w : b;
    const oppMs = playerColor === 'white' ? b : w;
    const isMyTurn = (playerColor === 'white' && currentTurn === 'w') || (playerColor === 'black' && currentTurn === 'b');

    const selfEl = document.getElementById('selfTimer');
    const oppEl = document.getElementById('opponentTimer');
    selfEl.textContent = formatTime(selfMs);
    oppEl.textContent = formatTime(oppMs);

    selfEl.classList.toggle('active', !gameOver && !isWaiting && isMyTurn);
    oppEl.classList.toggle('active', !gameOver && !isWaiting && !isMyTurn);
    selfEl.classList.toggle('low', selfMs <= 10_000);
    oppEl.classList.toggle('low', oppMs <= 10_000);
}

async function loadRoomsList() {
    const container = document.getElementById('roomsList');
    if (!container || currentRoomId) return;

    const res = await chessService.listRooms(false);
    if (!res.ok) return;

    const activeRooms = res.rooms.filter(r => r.status !== 'FINISHED');
    container.innerHTML = '';

    if (activeRooms.length === 0) {
        container.innerHTML = '<div class="empty-rooms">No active rooms</div>';
        return;
    }

    activeRooms.forEach(room => {
        const isFull = Boolean(room.blackPlayer) && room.blackPlayer.trim() !== '';
        const isPrivate = Boolean(room.isPrivate);
        const item = document.createElement('div');
        item.className = 'room-item';

        const label = document.createElement('span');
        label.textContent = isFull
            ? `${room.whitePlayer} vs ${room.blackPlayer}${isPrivate ? ' (private)' : ''}`
            : `${room.whitePlayer} (${isPrivate ? 'private' : 'waiting'})`;

        item.appendChild(label);

        if (isFull) {
            const btn = document.createElement('button');
            btn.textContent = 'Spectate';
            btn.onclick = () => spectateRoom(room.roomId);
            item.appendChild(btn);
        } else if (!isPrivate) {
            const btn = document.createElement('button');
            btn.textContent = 'Join';
            btn.onclick = () => joinRoomFromList(room.roomId);
            item.appendChild(btn);
        }

        container.appendChild(item);
    });
}

function joinRoomFromList(roomId) {
    setError('');
    pendingJoinRoomId = roomId;
    const input = document.getElementById('modalJoinNameInput');
    input.value = '';
    document.getElementById('joinNameModal').classList.remove('hidden');
    input.focus();
}

function closeJoinModal() {
    pendingJoinRoomId = null;
    document.getElementById('joinNameModal').classList.add('hidden');
}

async function confirmJoinFromModal() {
    const playerName = document.getElementById('modalJoinNameInput').value.trim();
    if (!playerName) {
        setError('Enter your name to join a room');
        return;
    }
    const roomId = pendingJoinRoomId;
    closeJoinModal();
    if (!roomId) return;

    const result = await chessService.enterOrJoinRoom(roomId, playerName);
    if (!result.ok) return setError(result.error);
    enterRoom(result.room.roomId, result.room, playerName, false);
}

async function spectateRoom(roomId) {
    setError('');
    const result = await chessService.spectateRoom(roomId);
    if (!result.ok) return setError(result.error);
    enterRoom(result.room.roomId, result.room, null, true);
}

async function createRoom() {
    const playerName = document.getElementById('playerName').value.trim();
    const isPrivateEl = document.getElementById('roomPrivateCheckbox');
    const isPrivate = isPrivateEl ? isPrivateEl.checked : false;
    setError('');
    const result = await chessService.createRoom(playerName, selectedMinutes, isPrivate);
    if (!result.ok) return setError(result.error);
    enterRoom(result.room.roomId, result.room, playerName, false);
}

async function joinRoom() {
    const roomId = document.getElementById('roomIdInput').value.trim();
    const playerName = document.getElementById('joinPlayerName').value.trim();
    setError('');
    const result = await chessService.enterOrJoinRoom(roomId, playerName);
    if (!result.ok) return setError(result.error);
    enterRoom(result.room.roomId, result.room, playerName, false);
}

function enterRoom(roomId, room, playerName, spectator = false) {
    if (roomsPollTimer) { clearInterval(roomsPollTimer); roomsPollTimer = null; }

    currentRoomId = roomId;
    activePlayerName = playerName;
    currentWhitePlayer = room.whitePlayer;
    currentBlackPlayer = room.blackPlayer || null;
    isSpectator = spectator;
    gameOver = false;
    playerColor = (!spectator && room.blackPlayer === playerName) ? 'black' : 'white';
    selectedSquare = null;
    currentFen = INITIAL_FEN;
    currentTurn = 'w';
    whiteTimeMs = typeof room.whiteTimeMs === 'number' ? room.whiteTimeMs : selectedMinutes * 60_000;
    blackTimeMs = typeof room.blackTimeMs === 'number' ? room.blackTimeMs : selectedMinutes * 60_000;
    lastSyncAt = Date.now();
    shownReactionIds.clear();

    document.getElementById('resignBtn').classList.toggle('hidden', isSpectator);
    document.getElementById('backToMenuBtn').classList.toggle('hidden', !isSpectator);

    const chatForm = document.getElementById('chatForm');
    if (chatForm) chatForm.classList.toggle('hidden', isSpectator);

    updateTimersUI();
    updateSpectatorBadge(room.spectatorCount || 0);

    if (!room.blackPlayer) {
        isWaiting = true;
        document.getElementById('roomCodeDisplay').textContent = roomId;
        showView('waitingView');
        renderBoard(currentFen);
    } else {
        isWaiting = false;
        updateRoomHeader(room);
        showView('gameView');
        loadGame();
        loadChat();
        pollReactions();
    }

    if (pollTimer) clearInterval(pollTimer);
    pollTimer = setInterval(pollState, 1000);
    if (clockTimer) clearInterval(clockTimer);
    clockTimer = setInterval(updateTimersUI, 250);
}

function updateRoomHeader(room) {
    currentWhitePlayer = room.whitePlayer;
    currentBlackPlayer = room.blackPlayer || null;
    if (isSpectator) {
        document.getElementById('selfName').textContent = room.whitePlayer;
        document.getElementById('opponentName').textContent = room.blackPlayer || 'Opponent';
        document.getElementById('roomInfo').textContent = '(Spectating)';
        return;
    }
    const oppName = playerColor === 'white' ? room.blackPlayer : room.whitePlayer;
    document.getElementById('selfName').textContent = activePlayerName;
    document.getElementById('opponentName').textContent = oppName || 'Opponent';
    document.getElementById('roomInfo').textContent = `Room (${room.roomId})`;
}

async function pollState() {
    if (!currentRoomId) return;
    const res = await chessService.getRoom(currentRoomId);
    if (!res.ok) {
        exitToMenu('Room has been deleted');
        return;
    }
    const room = res.data;

    if (room.blackPlayer) {
        isWaiting = false;
        updateRoomHeader(room);
        showView('gameView');
        await loadGame();
        await loadChat();
        await pollReactions();
    }
}

async function sendReaction(emoji) {
    if (!currentRoomId || isWaiting) return;
    const sender = isSpectator ? spectatorClientId : (activePlayerName || 'Espectador');
    await chessService.sendReaction(currentRoomId, sender, emoji);
    await pollReactions();
}

async function pollReactions() {
    if (!currentRoomId || isWaiting) return;
    const res = await chessService.getReactions(currentRoomId);
    if (!res.ok) return;

    const selfLabel = (document.getElementById('selfName')?.textContent || '').trim();
    const oppLabel = (document.getElementById('opponentName')?.textContent || '').trim();

    for (const r of res.reactions) {
        if (shownReactionIds.has(r.id)) continue;
        shownReactionIds.add(r.id);

        const sender = (r.sender || '').trim();
        if (r.isSpectator) {
            showSpectatorReaction(r.emoji);
        } else if (sender === selfLabel || (!isSpectator && sender === activePlayerName)) {
            showPlayerReaction('selfReaction', r.emoji);
        } else if (sender === oppLabel) {
            showPlayerReaction('opponentReaction', r.emoji);
        }
    }
}

function showPlayerReaction(elementId, emoji) {
    const el = document.getElementById(elementId);
    if (!el) return;

    if (playerReactionTimers[elementId]) {
        clearTimeout(playerReactionTimers[elementId]);
    }

    el.className = '';
    el.textContent = emoji;
    void el.offsetWidth;
    el.className = 'player-reaction';

    playerReactionTimers[elementId] = setTimeout(() => {
        el.textContent = '';
        el.className = '';
        delete playerReactionTimers[elementId];
    }, 3000);
}

function showSpectatorReaction(emoji) {
    const layer = document.getElementById('spectatorReactionsLayer');
    if (!layer) return;
    const span = document.createElement('span');
    span.className = 'spectator-reaction';
    span.textContent = emoji;
    span.style.top = `${8 + Math.random() * 78}%`;
    layer.appendChild(span);
    setTimeout(() => span.remove(), 3000);
}

async function loadChat() {
    if (!currentRoomId) return;
    const box = document.getElementById('chatMessages');
    if (!box) return;

    const res = await chessService.getChat(currentRoomId);
    if (!res.ok) return;

    box.innerHTML = res.messages
        .map(m => `<div class="chat-msg"><strong>${escapeHtml(m.sender)}:</strong> ${escapeHtml(m.text)}</div>`)
        .join('');
    box.scrollTop = box.scrollHeight;
}

async function sendChat(event) {
    event.preventDefault();
    if (!currentRoomId || isSpectator || !activePlayerName) return;
    const input = document.getElementById('chatInput');
    if (!input) return;
    const text = input.value.trim();
    if (!text) return;

    const res = await chessService.sendChatMessage(currentRoomId, activePlayerName, text);
    if (!res.ok) {
        setError(res.error);
        return;
    }
    input.value = '';
    await loadChat();
}

async function leaveRoom() {
    if (!currentRoomId) return;
    if (isSpectator) {
        exitToMenu();
        return;
    }
    setError('');
    const res = await chessService.leaveRoom(currentRoomId);
    if (!res.ok) return setError(res.error);
    exitToMenu();
}

async function resignGame() {
    if (!currentRoomId || gameOver || isSpectator) return;
    setError('');
    const res = await chessService.resignGame(currentRoomId, activePlayerName);
    if (!res.ok) return setError(res.error);
    exitToMenu(`You conceded, ${res.winner} wins`);
}

function exitToMenu(message = '') {
    if (pollTimer) { clearInterval(pollTimer); pollTimer = null; }
    if (clockTimer) { clearInterval(clockTimer); clockTimer = null; }
    Object.values(playerReactionTimers).forEach(clearTimeout);
    Object.keys(playerReactionTimers).forEach(k => delete playerReactionTimers[k]);
    currentRoomId = null;
    activePlayerName = null;
    currentWhitePlayer = null;
    currentBlackPlayer = null;
    playerColor = 'white';
    selectedSquare = null;
    pendingPromotion = null;
    pendingJoinRoomId = null;
    isWaiting = false;
    isSpectator = false;
    gameOver = false;
    currentFen = INITIAL_FEN;
    currentTurn = 'w';
    whiteTimeMs = selectedMinutes * 60_000;
    blackTimeMs = selectedMinutes * 60_000;
    lastSyncAt = Date.now();
    shownReactionIds.clear();
    document.getElementById('promotionModal').style.display = 'none';
    document.getElementById('joinNameModal').classList.add('hidden');
    document.getElementById('playerName').value = '';
    document.getElementById('joinPlayerName').value = '';
    document.getElementById('roomIdInput').value = '';
    document.getElementById('status').textContent = '';
    const selfReaction = document.getElementById('selfReaction');
    const oppReaction = document.getElementById('opponentReaction');
    const spectatorLayer = document.getElementById('spectatorReactionsLayer');
    if (selfReaction) selfReaction.textContent = '';
    if (oppReaction) oppReaction.textContent = '';
    if (spectatorLayer) spectatorLayer.innerHTML = '';
    const chatBox = document.getElementById('chatMessages');
    if (chatBox) chatBox.innerHTML = '';
    const isPrivateEl = document.getElementById('roomPrivateCheckbox');
    if (isPrivateEl) isPrivateEl.checked = false;
    updateSpectatorBadge(0);
    showView('menuView');
    updateTimersUI();
    renderBoard(currentFen);
    setError(message);

    loadRoomsList();
    if (roomsPollTimer) clearInterval(roomsPollTimer);
    roomsPollTimer = setInterval(loadRoomsList, 3000);
}

function updateStatus(data) {
    currentTurn = data.fen.split(' ')[1];
    const turn = currentTurn === 'w' ? 'White' : 'Black';
    const gameStatus = data.status || 'ACTIVE';
    const statusEl = document.getElementById('status');

    if (typeof data.whiteTimeMs === 'number') whiteTimeMs = data.whiteTimeMs;
    if (typeof data.blackTimeMs === 'number') blackTimeMs = data.blackTimeMs;
    lastSyncAt = Date.now();

    if (gameStatus === 'TIMEOUT') {
        statusEl.textContent = `Time out, ${data.winner} wins`;
        endGameUI();
    } else if (gameStatus === 'RESIGNED') {
        statusEl.textContent = (!isSpectator && data.winner === activePlayerName)
            ? 'Your opponent conceded, You win'
            : `Game over, ${data.winner} wins`;
        endGameUI();
    } else if (gameStatus === 'CHECKMATE') {
        const winner = turn === 'White' ? 'Black' : 'White';
        statusEl.textContent = `Game ended: Checkmate, ${winner} wins`;
        endGameUI();
    } else if (gameStatus === 'STALEMATE') {
        statusEl.textContent = 'Game ended: Draw by stalemate';
        endGameUI();
    } else if (gameStatus === 'DRAW_50_MOVES') {
        statusEl.textContent = 'Game ended: Draw by 50-move rule';
        endGameUI();
    } else if (gameStatus === 'DRAW_THREEFOLD') {
        statusEl.textContent = 'Game ended: Draw by threefold repetition';
        endGameUI();
    } else if (gameStatus === 'CHECK') {
        statusEl.textContent = `Turn: ${turn} (CHECK)`;
        gameOver = false;
    } else {
        statusEl.textContent = `Turn: ${turn}`;
        gameOver = false;
    }
    updateTimersUI();
}

function endGameUI() {
    gameOver = true;
    document.getElementById('resignBtn').classList.add('hidden');
    document.getElementById('backToMenuBtn').classList.remove('hidden');
}

async function loadGame() {
    if (!currentRoomId) return;
    const res = await chessService.getGame(currentRoomId, isSpectator ? spectatorClientId : null);
    if (!res.ok || !res.data) {
        renderBoard(currentFen);
        return;
    }
    const data = res.data;
    currentFen = data.fen;
    renderBoard(data.fen);
    updateStatus(data);
    updateSpectatorBadge(data.spectatorCount || 0);
}

function getPieceAt(fen, coord) {
    const placement = fen.split(' ')[0];
    const ranks = placement.split('/');
    const fileIndex = 'abcdefgh'.indexOf(coord[0]);
    const rankRow = 8 - Number(coord[1]);

    let file = 0;
    for (const ch of ranks[rankRow]) {
        if (/\d/.test(ch)) file += Number(ch);
        else {
            if (file === fileIndex) return ch;
            file++;
        }
    }
    return null;
}

function isPromotionMove(from, to) {
    const piece = getPieceAt(currentFen, from);
    const turn = currentFen.split(' ')[1];
    const toRank = Number(to[1]);
    return (piece === 'P' && toRank === 8 && playerColor === 'white' && turn === 'w')
        || (piece === 'p' && toRank === 1 && playerColor === 'black' && turn === 'b');
}

function openPromotionModal(from, to) {
    pendingPromotion = { from, to };
    const buttons = document.querySelectorAll('.promo-options button');
    const symbols = playerColor === 'white' ? ['♕', '♖', '♗', '♘'] : ['♛', '♜', '♝', '♞'];
    buttons.forEach((btn, i) => btn.textContent = symbols[i]);
    document.getElementById('promotionModal').style.display = 'flex';
}

function choosePromotion(code) {
    if (!pendingPromotion) return;
    const { from, to } = pendingPromotion;
    pendingPromotion = null;
    document.getElementById('promotionModal').style.display = 'none';
    sendMove(from, to, code);
}

async function sendMove(from, to, promotion = null) {
    setError('');
    const res = await chessService.makeMove(currentRoomId, from, to, activePlayerName, promotion);
    if (!res.ok) return setError(res.error);
    currentFen = res.game.fen;
    renderBoard(res.game.fen);
    updateStatus(res.game);
    loadGame();
}

function renderBoard(fen) {
    const boardEl = document.getElementById('board');
    const rankEl = document.getElementById('rankCoords');
    const fileEl = document.getElementById('fileCoords');
    boardEl.innerHTML = '';
    rankEl.innerHTML = '';
    fileEl.innerHTML = '';

    const placement = fen.split(' ')[0];
    const ranks = placement.split('/');
    const files = 'abcdefgh';

    const grid = Array.from({ length: 8 }, () => Array(8).fill(''));
    for (let r = 0; r < 8; r++) {
        let file = 0;
        for (const ch of ranks[r]) {
            if (/\d/.test(ch)) file += Number(ch);
            else {
                grid[r][file] = PIECES[ch] || '';
                file++;
            }
        }
    }

    const rowOrder = playerColor === 'black' ? [7, 6, 5, 4, 3, 2, 1, 0] : [0, 1, 2, 3, 4, 5, 6, 7];
    const colOrder = playerColor === 'black' ? [7, 6, 5, 4, 3, 2, 1, 0] : [0, 1, 2, 3, 4, 5, 6, 7];

    for (const r of rowOrder) {
        const label = document.createElement('div');
        label.textContent = String(8 - r);
        rankEl.appendChild(label);
    }

    for (const f of colOrder) {
        const label = document.createElement('div');
        label.textContent = files[f];
        fileEl.appendChild(label);
    }

    for (const r of rowOrder) {
        for (const f of colOrder) {
            addSquare(boardEl, f, r, grid[r][f]);
        }
    }
}

function addSquare(boardEl, file, rankRow, symbol) {
    const files = 'abcdefgh';
    const rankNum = 8 - rankRow;
    const coord = `${files[file]}${rankNum}`;

    const div = document.createElement('div');
    div.className = `square ${(file + rankRow) % 2 === 0 ? 'light' : 'dark'}`;
    if (selectedSquare === coord) div.classList.add('selected');
    div.textContent = symbol;

    div.onclick = () => {
        if (!currentRoomId || document.getElementById('gameView').classList.contains('hidden')) return;
        if (gameOver || isSpectator) return;
        if (!selectedSquare) {
            selectedSquare = coord;
            renderBoard(currentFen);
        } else if (selectedSquare === coord) {
            selectedSquare = null;
            renderBoard(currentFen);
        } else {
            const from = selectedSquare;
            selectedSquare = null;
            if (isPromotionMove(from, coord)) {
                openPromotionModal(from, coord);
            } else {
                sendMove(from, coord);
            }
        }
    };

    boardEl.appendChild(div);
}

function setError(msg) {
    const errorEl = document.getElementById('error');
    if (errorEl) errorEl.textContent = msg || '';
}

Object.assign(window, {
    selectMode,
    createRoom,
    joinRoom,
    leaveRoom,
    resignGame,
    exitToMenu,
    choosePromotion,
    sendChat,
    sendReaction,
    spectateRoom,
    closeJoinModal,
    confirmJoinFromModal
});

renderBoard(currentFen);
loadRoomsList();
roomsPollTimer = setInterval(loadRoomsList, 3000);

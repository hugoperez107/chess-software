export function createHttpChessAdapter(baseUrl = 'http://localhost:8080') {
    async function request(path, options = {}) {
        const res = await fetch(`${baseUrl}${path}`, options);
        if (res.status === 204) return { ok: true, status: 204, data: null };

        const text = await res.text();
        let data = null;
        if (text) {
            try {
                data = JSON.parse(text);
            } catch {
                data = { error: text };
            }
        }
        return { ok: res.ok, status: res.status, data };
    }

    return {
        createRoom(playerName, minutes, isPrivate = false) {
            return request('/api/rooms', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ playerName, minutes, isPrivate })
            });
        },
        listRooms(onlyWaiting = false) {
            const query = onlyWaiting ? '?waiting=true' : '';
            return request(`/api/rooms${query}`);
        },
        getRoom(roomId) {
            return request(`/api/rooms/${roomId}`);
        },
        joinRoom(roomId, playerName) {
            return request(`/api/rooms/${roomId}/join`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ playerName })
            });
        },
        deleteRoom(roomId, keepalive = false) {
            return request(`/api/rooms/${roomId}`, { method: 'DELETE', keepalive });
        },
        getGame(roomId, spectatorId = null) {
            const query = spectatorId ? `?spectatorId=${encodeURIComponent(spectatorId)}` : '';
            return request(`/api/rooms/${roomId}/game${query}`);
        },
        sendMove(roomId, payload) {
            return request(`/api/rooms/${roomId}/moves`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });
        },
        resign(roomId, playerName) {
            return request(`/api/rooms/${roomId}/resign`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ playerName })
            });
        },
        getChat(roomId) {
            return request(`/api/rooms/${roomId}/chat`);
        },
        sendChatMessage(roomId, sender, text) {
            return request(`/api/rooms/${roomId}/chat`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ sender, text })
            });
        },
        getReactions(roomId) {
            return request(`/api/rooms/${encodeURIComponent(roomId)}/reactions`);
        },
        sendReaction(roomId, sender, emoji) {
            return request(`/api/rooms/${encodeURIComponent(roomId)}/reactions`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ sender, emoji })
            });
        }
    };
}

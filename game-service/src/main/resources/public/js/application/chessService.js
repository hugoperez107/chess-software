export function createChessService(adapter) {
    return {
        async createRoom(playerName, minutes, isPrivate = false) {
            if (!playerName) return { ok: false, error: 'Enter your name' };
            const res = await adapter.createRoom(playerName, minutes, isPrivate);
            if (!res.ok) return { ok: false, error: res.data?.error || 'Error creating room' };
            return { ok: true, room: res.data };
        },

        async listRooms(onlyWaiting = false) {
            const res = await adapter.listRooms(onlyWaiting);
            if (!res.ok) return { ok: false, error: res.data?.error || 'Error loading rooms' };
            return { ok: true, rooms: res.data || [] };
        },

        async enterOrJoinRoom(roomId, playerName) {
            if (!roomId || !playerName) {
                return { ok: false, error: 'Enter your name and the Room ID' };
            }

            const check = await adapter.getRoom(roomId);
            if (!check.ok) return { ok: false, error: 'Room not found' };

            let room = check.data;
            if (room.status === 'WAITING' && room.whitePlayer !== playerName) {
                const joined = await adapter.joinRoom(roomId, playerName);
                if (!joined.ok) return { ok: false, error: joined.data?.error || 'Error joining room' };
                room = joined.data;
            } else if (room.status === 'PLAYING' && room.whitePlayer !== playerName && room.blackPlayer !== playerName) {
                return { ok: false, error: 'Room is full' };
            } else if (room.status === 'FINISHED' && room.whitePlayer !== playerName && room.blackPlayer !== playerName) {
                return { ok: false, error: 'Room is already finished' };
            }

            return { ok: true, room };
        },

        async spectateRoom(roomId) {
            const res = await adapter.getRoom(roomId);
            if (!res.ok) return { ok: false, error: 'Room not found' };
            if (!res.data.blackPlayer || res.data.blackPlayer.trim() === '') {
                return { ok: false, error: 'Cannot spectate until both players have joined' };
            }
            return { ok: true, room: res.data };
        },

        getRoom(roomId) {
            return adapter.getRoom(roomId);
        },

        async leaveRoom(roomId) {
            const res = await adapter.deleteRoom(roomId);
            if (!res.ok && res.status !== 404) {
                return { ok: false, error: res.data?.error || 'Could not leave room' };
            }
            return { ok: true };
        },

        leaveRoomOnExit(roomId) {
            return adapter.deleteRoom(roomId, true);
        },

        getGame(roomId, spectatorId = null) {
            return adapter.getGame(roomId, spectatorId);
        },

        async makeMove(roomId, from, to, playerName, promotion = null) {
            const payload = { from, to, playerName };
            if (promotion) payload.promotion = promotion;
            const res = await adapter.sendMove(roomId, payload);
            if (!res.ok) return { ok: false, error: res.data?.error || 'Invalid move' };
            return { ok: true, game: res.data };
        },

        async resignGame(roomId, playerName) {
            const res = await adapter.resign(roomId, playerName);
            if (!res.ok) return { ok: false, error: res.data?.error || 'Could not concede' };
            return { ok: true, winner: res.data?.winner };
        },

        async getChat(roomId) {
            const res = await adapter.getChat(roomId);
            if (!res.ok) return { ok: false, messages: [] };
            return { ok: true, messages: res.data || [] };
        },

        async sendChatMessage(roomId, sender, text) {
            const clean = (text || '').trim();
            if (!clean) return { ok: false, error: 'Message cannot be empty' };
            const res = await adapter.sendChatMessage(roomId, sender, clean);
            if (!res.ok) return { ok: false, error: res.data?.error || 'Could not send message' };
            return { ok: true, message: res.data };
        },

        async getReactions(roomId) {
            try {
                const res = await adapter.getReactions(roomId);
                if (!res.ok || !Array.isArray(res.data)) return { ok: false, reactions: [] };
                return { ok: true, reactions: res.data };
            } catch {
                return { ok: false, reactions: [] };
            }
        },

        async sendReaction(roomId, sender, emoji) {
            try {
                const res = await adapter.sendReaction(roomId, sender, emoji);
                if (!res.ok) return { ok: false, error: res.data?.error || 'Could not send reaction' };
                return { ok: true, reaction: res.data };
            } catch {
                return { ok: false, error: 'Network error' };
            }
        }
    };
}

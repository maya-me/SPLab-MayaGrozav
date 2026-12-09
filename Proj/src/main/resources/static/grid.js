const Grid = {
    WIDTH: 160,
    HEIGHT: 90,
    BYTES: 1800,

    empty() {
        return new Uint8Array(Grid.BYTES);
    },

    isInside(x, y) {
        return x >= 0 && x < Grid.WIDTH && y >= 0 && y < Grid.HEIGHT;
    },

    get(bits, x, y) {
        const index = y * Grid.WIDTH + x;
        return (bits[index >> 3] & (0x80 >> (index & 7))) !== 0;
    },

    set(bits, x, y, black) {
        if (!Grid.isInside(x, y)) {
            return;
        }
        const index = y * Grid.WIDTH + x;
        const mask = 0x80 >> (index & 7);
        if (black) {
            bits[index >> 3] |= mask;
        } else {
            bits[index >> 3] &= ~mask;
        }
    },

    paint(bits, x, y, size, black) {
        const reach = size === 3 ? 1 : 0;
        for (let dy = -reach; dy <= reach; dy++) {
            for (let dx = -reach; dx <= reach; dx++) {
                Grid.set(bits, x + dx, y + dy, black);
            }
        }
    },

    line(x0, y0, x1, y1) {
        const cells = [];
        const dx = Math.abs(x1 - x0);
        const dy = -Math.abs(y1 - y0);
        const sx = x0 < x1 ? 1 : -1;
        const sy = y0 < y1 ? 1 : -1;
        let error = dx + dy;
        let x = x0;
        let y = y0;
        while (true) {
            cells.push([x, y]);
            if (x === x1 && y === y1) {
                return cells;
            }
            const doubled = 2 * error;
            if (doubled >= dy) {
                error += dy;
                x += sx;
            }
            if (doubled <= dx) {
                error += dx;
                y += sy;
            }
        }
    },

    blackCount(bits) {
        let count = 0;
        for (const value of bits) {
            let v = value;
            while (v) {
                count += v & 1;
                v >>= 1;
            }
        }
        return count;
    },

    toBase64(bits) {
        let binary = '';
        for (const value of bits) {
            binary += String.fromCharCode(value);
        }
        return btoa(binary);
    },

    fromBase64(text) {
        const binary = atob(text);
        const bits = new Uint8Array(binary.length);
        for (let i = 0; i < binary.length; i++) {
            bits[i] = binary.charCodeAt(i);
        }
        return bits;
    }
};

if (typeof module !== 'undefined') {
    module.exports = Grid;
}

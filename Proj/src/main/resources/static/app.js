const state = {
    films: [],
    filmId: null,
    film: null,
    props: [],
    cast: [],
    summary: null,
    editor: null,
    mode: 'edit',
    storyboard: null
};

const CELL = 4;

function el(tag, attrs, ...children) {
    const node = document.createElement(tag);
    for (const [key, value] of Object.entries(attrs || {})) {
        if (key === 'class') {
            node.className = value;
        } else if (key.startsWith('on')) {
            node.addEventListener(key.slice(2), value);
        } else if (value === true) {
            node.setAttribute(key, '');
        } else if (value !== null && value !== undefined && value !== false) {
            node.setAttribute(key, value);
        }
    }
    for (const child of children.flat()) {
        if (child !== null && child !== undefined && child !== false) {
            node.append(child instanceof Node ? child : String(child));
        }
    }
    return node;
}

class ApiError extends Error {
    constructor(status, message, usedIn) {
        super(message);
        this.status = status;
        this.usedIn = usedIn || [];
    }
}

async function api(method, url, body) {
    const options = { method, headers: {} };
    if (body !== undefined) {
        options.headers['Content-Type'] = 'application/json';
        options.body = JSON.stringify(body);
    }
    const response = await fetch(url, options);
    if (response.status === 204) {
        return null;
    }
    const data = await response.json().catch(() => null);
    if (!response.ok) {
        const message = data && data.error ? data.error : 'Eroare ' + response.status;
        throw new ApiError(response.status, message, data && data.usedIn);
    }
    return data;
}

function showError(error) {
    const box = document.getElementById('error');
    const details = error.usedIn && error.usedIn.length
        ? el('ul', {}, error.usedIn.map(place => el('li', {}, place)))
        : null;
    box.replaceChildren(el('strong', {}, error.message), details);
    box.hidden = false;
}

function clearError() {
    const box = document.getElementById('error');
    box.hidden = true;
    box.replaceChildren();
}

async function run(action) {
    clearError();
    try {
        await action();
    } catch (error) {
        showError(error);
    }
    await refresh();
}

function formValues(form) {
    return Object.fromEntries(new FormData(form).entries());
}

function optionalNumber(value) {
    return value === undefined || value === '' ? null : Number(value);
}

function money(value) {
    return value === null || value === undefined ? '-' : Number(value).toFixed(2) + ' RON';
}

function duration(seconds) {
    const minutes = Math.floor(seconds / 60);
    const rest = String(seconds % 60).padStart(2, '0');
    return minutes + ':' + rest;
}

async function refresh() {
    state.films = await api('GET', '/films');
    if (!state.films.some(film => film.id === state.filmId)) {
        state.filmId = state.films.length ? state.films[0].id : null;
    }
    if (state.filmId === null) {
        state.film = null;
        state.editor = null;
    } else {
        const id = state.filmId;
        [state.film, state.props, state.cast, state.summary] = await Promise.all([
            api('GET', '/films/' + id),
            api('GET', '/films/' + id + '/props'),
            api('GET', '/films/' + id + '/cast'),
            api('GET', '/films/' + id + '/summary')
        ]);
        state.storyboard = state.mode === 'storyboard'
            ? await api('GET', '/films/' + id + '/storyboard')
            : null;
        if (state.editor && !findShot(state.editor.shotId)) {
            state.editor = null;
        }
    }
    render();
}

function render() {
    renderFilmList();
    const view = document.getElementById('film-view');
    view.replaceChildren(state.film ? renderFilm() : el('p', { class: 'empty' }, 'Adaugă un film ca să începi.'));
}

function renderFilmList() {
    const list = document.getElementById('film-list');
    list.replaceChildren(...state.films.map(film => el('li', {},
        el('button', {
            class: film.id === state.filmId ? 'active' : '',
            onclick: () => {
                if (film.id !== state.filmId && confirmDiscard()) {
                    state.filmId = film.id;
                    state.editor = null;
                    run(async () => {});
                }
            }
        }, film.title))));
}

function renderFilm() {
    const film = state.film;
    return el('div', {},
        el('div', { class: 'film-header' },
            el('div', {},
                el('h2', {}, film.title),
                el('div', { class: 'muted' },
                    film.budgetCap === null ? 'Fără plafon de buget' : 'Plafon buget: ' + money(film.budgetCap))),
            el('div', { class: 'toolbar' },
                modeButton('edit', 'Editare'),
                modeButton('storyboard', 'Storyboard'),
                el('button', {
                    class: 'danger',
                    onclick: () => {
                        if (confirm('Ștergi filmul „' + film.title + '” cu tot conținutul?')) {
                            run(() => api('DELETE', '/films/' + film.id));
                        }
                    }
                }, 'Șterge filmul'))),
        state.mode === 'storyboard' ? renderStoryboard() : el('div', { class: 'columns' },
            el('div', { class: 'column' },
                state.editor ? renderEditor() : null,
                film.scenes.map((scene, index) => renderScene(scene, index)),
                renderSceneForm(film)),
            el('div', { class: 'column' },
                renderSummary(),
                renderProps(film),
                renderCast(film))));
}

function modeButton(mode, label) {
    return el('button', {
        type: 'button',
        class: state.mode === mode ? 'tool active' : 'tool',
        onclick: () => {
            if (state.mode !== mode && (mode === 'edit' || confirmDiscard())) {
                state.mode = mode;
                if (mode === 'storyboard') {
                    state.editor = null;
                }
                run(async () => {});
            }
        }
    }, label);
}

function renderStoryboard() {
    const board = state.storyboard;
    if (!board) {
        return el('p', { class: 'empty' }, 'Se încarcă...');
    }
    if (!board.scenes.length) {
        return el('p', { class: 'empty' }, 'Filmul nu are încă scene.');
    }
    return el('div', { class: 'strip' }, board.scenes.map(scene => el('section', { class: 'sb-scene' },
        el('div', { class: 'sb-scene-head' },
            el('strong', {}, 'Scena ' + scene.number + ': ' + scene.title),
            scene.description ? el('span', { class: 'muted' }, ' · ' + scene.description) : null),
        el('div', { class: 'sb-frames' },
            scene.frames.length
                ? scene.frames.map(frame => renderFrame(board, scene, frame))
                : renderEmptyScene(scene)))));
}

function renderFrame(board, scene, frame) {
    const canvas = el('canvas', { class: 'sb-sketch', width: Grid.WIDTH * 2, height: Grid.HEIGHT * 2 });
    const bits = frame.sketchBits ? Grid.fromBase64(frame.sketchBits) : Grid.empty();
    drawGrid(canvas, bits, frame.markers, 2, false);
    return el('article', { class: 'sb-frame', 'data-shot': frame.shotId },
        el('div', { class: 'sb-meta' },
            el('span', {}, board.filmTitle + ' · Scena ' + scene.number + ' · Cadrul ' + frame.number
                + ' (' + frame.numberInScene + '/' + scene.frames.length + ')'),
            el('span', { class: 'tag' }, frame.durationSec + 's')),
        el('div', { class: 'sb-title' }, frame.title),
        el('div', { class: 'sb-image' },
            canvas,
            frame.sketchBits ? null : el('span', { class: 'sb-nosketch' }, 'fără schiță')),
        renderFrameTexts(frame.texts),
        frame.cast.length ? el('div', { class: 'sb-line' }, el('strong', {}, 'Personaje: '), frame.cast.join(', ')) : null,
        frame.props.length ? el('div', { class: 'sb-line' }, el('strong', {}, 'Obiecte: '), frame.props.join(', ')) : null);
}

function renderEmptyScene(scene) {
    return el('article', { class: 'sb-frame sb-empty' },
        el('div', { class: 'sb-title' }, 'Scenă fără cadre'),
        el('p', { class: 'empty' }, 'Adaugă cadre în modul Editare.'));
}

function renderFrameTexts(texts) {
    if (!texts.length) {
        return null;
    }
    return el('ul', { class: 'sb-texts' }, texts.map(text => text.type === 'DIRECTION'
        ? el('li', { class: 'el-direction' }, text.text)
        : el('li', {}, text.castMemberName ? el('strong', {}, text.castMemberName + ': ') : null, '„' + text.text + '”')));
}

function renderSceneForm(film) {
    return el('form', {
        class: 'card inline',
        onsubmit: event => {
            event.preventDefault();
            const values = formValues(event.target);
            run(() => api('POST', '/films/' + film.id + '/scenes', {
                title: values.title,
                description: values.description || null
            }));
        }
    },
    el('input', { name: 'title', placeholder: 'Titlu scenă', required: true }),
    el('input', { name: 'description', placeholder: 'Descriere (opțional)' }),
    el('button', { type: 'submit' }, 'Adaugă scenă'));
}

function renderScene(scene, index) {
    return el('section', { class: 'card scene' },
        el('div', { class: 'scene-head' },
            el('h3', {}, 'Scena ' + (index + 1) + ': ' + scene.title),
            el('button', {
                class: 'ghost',
                title: 'Șterge scena',
                onclick: () => {
                    if (confirm('Ștergi scena „' + scene.title + '”?')) {
                        run(() => api('DELETE', '/scenes/' + scene.id));
                    }
                }
            }, '✕')),
        scene.description ? el('div', { class: 'muted' }, scene.description) : null,
        scene.shots.length
            ? el('ol', { class: 'elements' }, scene.shots.map(renderShot))
            : el('p', { class: 'empty' }, 'Scena nu are cadre.'),
        renderShotForm(scene));
}

function renderShot(shot) {
    return el('li', { class: 'shot' },
        el('div', { class: 'shot-head' },
            el('span', { class: 'el-shot' },
                'Cadru: ' + shot.title,
                el('span', { class: 'tag' }, shot.durationSec + 's'),
                el('span', { class: 'tag' }, shot.hasSketch ? 'schiță' : 'fără schiță'),
                el('span', { class: 'tag' }, shot.markers.length + ' markere')),
            el('button', { class: 'ghost edit', onclick: () => openEditor(shot.id) }, 'Editează'),
            el('button', {
                class: 'ghost',
                title: 'Șterge cadrul',
                onclick: () => {
                    if (confirm('Ștergi cadrul „' + shot.title + '” cu textele lui?')) {
                        run(() => api('DELETE', '/shots/' + shot.id));
                    }
                }
            }, '✕')),
        shot.texts.length
            ? el('ul', { class: 'shot-texts' }, shot.texts.map(renderText))
            : null,
        renderTextForm(shot));
}

function renderText(text) {
    const content = text.type === 'DIRECTION'
        ? el('span', { class: 'el-direction' }, text.text)
        : el('span', {}, text.castMemberName ? el('strong', {}, text.castMemberName + ': ') : null, '„' + text.text + '”');
    return el('li', {},
        content,
        el('button', {
            class: 'ghost',
            title: 'Șterge',
            onclick: () => run(() => api('DELETE', '/texts/' + text.id))
        }, '✕'));
}

function renderTextForm(shot) {
    const kind = el('select', { name: 'kind' },
        el('option', { value: 'directions' }, 'Indicație'),
        el('option', { value: 'dialogue' }, 'Replică'));
    const castSelect = el('select', { name: 'castMemberId', hidden: true },
        el('option', { value: '' }, '(fără personaj)'),
        state.cast.map(member => el('option', { value: member.id }, member.name)));
    kind.addEventListener('change', () => {
        castSelect.hidden = kind.value !== 'dialogue';
    });
    return el('form', {
        class: 'inline',
        onsubmit: event => {
            event.preventDefault();
            const values = formValues(event.target);
            const body = values.kind === 'dialogue'
                ? { text: values.text, castMemberId: optionalNumber(values.castMemberId) }
                : { text: values.text };
            run(() => api('POST', '/shots/' + shot.id + '/' + values.kind, body));
        }
    }, kind, castSelect, el('input', { name: 'text', placeholder: 'Text' }), el('button', { type: 'submit' }, 'Adaugă'));
}

function renderShotForm(scene) {
    return el('form', {
        class: 'inline',
        onsubmit: event => {
            event.preventDefault();
            const values = formValues(event.target);
            run(() => api('POST', '/scenes/' + scene.id + '/shots', {
                title: values.title,
                durationSec: optionalNumber(values.durationSec) || 0
            }));
        }
    },
    el('input', { name: 'title', placeholder: 'Titlu cadru nou' }),
    el('input', { name: 'durationSec', type: 'number', min: '1', placeholder: 'Secunde' }),
    el('button', { type: 'submit' }, 'Adaugă cadru'));
}

function renderProps(film) {
    return el('section', { class: 'card' },
        el('h3', {}, 'Recuzită'),
        state.props.length
            ? el('table', {},
                el('tr', {}, el('th', {}, 'Titlu'), el('th', {}, 'Tip'), el('th', { class: 'num' }, 'Preț'), el('th', {})),
                state.props.map(prop => el('tr', {},
                    el('td', {}, prop.title, prop.details ? el('div', { class: 'muted' }, prop.details) : null),
                    el('td', {}, prop.type === 'BACKGROUND' ? 'fundal' : 'obiect'),
                    el('td', { class: 'num' }, money(prop.price)),
                    el('td', { class: 'num' }, el('button', {
                        class: 'ghost',
                        title: 'Șterge',
                        onclick: () => run(() => api('DELETE', '/props/' + prop.id))
                    }, '✕')))))
            : el('p', { class: 'empty' }, 'Nicio recuzită.'),
        el('form', {
            class: 'inline',
            onsubmit: event => {
                event.preventDefault();
                const values = formValues(event.target);
                run(() => api('POST', '/films/' + film.id + '/props', {
                    title: values.title,
                    details: values.details || null,
                    price: optionalNumber(values.price),
                    type: values.type
                }));
            }
        },
        el('input', { name: 'title', placeholder: 'Titlu', required: true }),
        el('input', { name: 'price', type: 'number', min: '0', step: '0.01', placeholder: 'Preț', required: true }),
        el('select', { name: 'type' },
            el('option', { value: 'PROP' }, 'obiect'),
            el('option', { value: 'BACKGROUND' }, 'fundal')),
        el('input', { name: 'details', placeholder: 'Detalii (opțional)' }),
        el('button', { type: 'submit' }, 'Adaugă')));
}

function renderCast(film) {
    return el('section', { class: 'card' },
        el('h3', {}, 'Personaje'),
        state.cast.length
            ? el('table', {}, state.cast.map(member => el('tr', {},
                el('td', {}, member.name),
                el('td', { class: 'num' }, el('button', {
                    class: 'ghost',
                    title: 'Șterge',
                    onclick: () => run(() => api('DELETE', '/cast/' + member.id))
                }, '✕')))))
            : el('p', { class: 'empty' }, 'Niciun personaj.'),
        el('form', {
            class: 'inline',
            onsubmit: event => {
                event.preventDefault();
                const values = formValues(event.target);
                run(() => api('POST', '/films/' + film.id + '/cast', { name: values.name }));
            }
        },
        el('input', { name: 'name', placeholder: 'Nume', required: true }),
        el('button', { type: 'submit' }, 'Adaugă')));
}

function renderSummary() {
    const summary = state.summary;
    const budget = summary.budget;
    let verdict = null;
    if (budget.withinCap === true) {
        verdict = el('span', { class: 'badge ok' }, 'în buget');
    } else if (budget.withinCap === false) {
        verdict = el('span', { class: 'badge over' }, 'peste buget');
    }
    return el('section', { class: 'card summary' },
        el('h3', {}, 'Summary'),
        el('h4', {}, 'Durată'),
        el('div', {}, 'Total: ', el('strong', { id: 'summary-runtime' }, duration(summary.runtime.totalSec))),
        summary.runtime.scenes.length
            ? el('table', {},
                el('tr', {}, el('th', {}, 'Scenă'), el('th', { class: 'num' }, 'Cadre'), el('th', { class: 'num' }, 'Durată')),
                summary.runtime.scenes.map(scene => el('tr', {},
                    el('td', {}, scene.title),
                    el('td', { class: 'num' }, scene.shots),
                    el('td', { class: 'num' }, duration(scene.durationSec)))))
            : null,
        el('h4', {}, 'Buget'),
        el('div', {},
            'Total: ', el('strong', { id: 'summary-budget' }, money(budget.total)),
            budget.cap !== null ? ' din ' + money(budget.cap) : '',
            ' ', verdict),
        budget.props.length
            ? el('table', {},
                el('tr', {}, el('th', {}, 'Obiect'), el('th', { class: 'num' }, 'Buc.'), el('th', { class: 'num' }, 'Cost')),
                budget.props.map(prop => el('tr', {},
                    el('td', {}, prop.title),
                    el('td', { class: 'num' }, prop.quantity),
                    el('td', { class: 'num' }, money(prop.cost)))))
            : el('p', { class: 'empty' }, 'Nicio recuzită folosită în cadre.'),
        budget.unusedProps.length
            ? el('div', { class: 'muted' }, 'Nefolosite: ' + budget.unusedProps.join(', '))
            : null,
        el('h4', {}, 'Personaje'),
        summary.cast.length
            ? el('table', {},
                el('tr', {}, el('th', {}, 'Nume'), el('th', { class: 'num' }, 'Replici'), el('th', { class: 'num' }, 'Cadre'), el('th', {}, 'Scene')),
                summary.cast.map(member => el('tr', {},
                    el('td', {}, member.name),
                    el('td', { class: 'num' }, member.lines),
                    el('td', { class: 'num' }, member.shots),
                    el('td', {}, member.scenes.join(', ')))))
            : el('p', { class: 'empty' }, 'Niciun personaj.'));
}

function findShot(shotId) {
    if (!state.film) {
        return null;
    }
    for (const scene of state.film.scenes) {
        for (const shot of scene.shots) {
            if (shot.id === shotId) {
                return shot;
            }
        }
    }
    return null;
}

function confirmDiscard() {
    return !state.editor || !state.editor.dirty || confirm('Ai modificări nesalvate în schiță. Renunți la ele?');
}

async function openEditor(shotId) {
    if (state.editor && state.editor.shotId === shotId) {
        return;
    }
    if (!confirmDiscard()) {
        return;
    }
    const editor = { shotId, bits: Grid.empty(), undo: [], tool: 'brush', size: 1, target: '', dirty: false, stroke: null };
    state.editor = editor;
    clearError();
    try {
        const sketch = await api('GET', '/shots/' + shotId + '/sketch');
        editor.bits = Grid.fromBase64(sketch.bits);
    } catch (error) {
        if (error.status !== 404) {
            showError(error);
        }
    }
    render();
}

function closeEditor() {
    if (confirmDiscard()) {
        state.editor = null;
        render();
    }
}

function pushUndo(editor) {
    editor.undo.push(editor.bits.slice());
    if (editor.undo.length > 30) {
        editor.undo.shift();
    }
}

function cellAt(canvas, event) {
    const rect = canvas.getBoundingClientRect();
    return [
        Math.floor((event.clientX - rect.left) / rect.width * Grid.WIDTH),
        Math.floor((event.clientY - rect.top) / rect.height * Grid.HEIGHT)
    ];
}

function drawCanvas(canvas, editor, shot) {
    drawGrid(canvas, editor.bits, shot.markers, CELL, true);
}

function drawGrid(canvas, bits, markers, cell, withLabels) {
    const context = canvas.getContext('2d');
    context.fillStyle = '#fff';
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.fillStyle = '#111';
    for (let y = 0; y < Grid.HEIGHT; y++) {
        for (let x = 0; x < Grid.WIDTH; x++) {
            if (Grid.get(bits, x, y)) {
                context.fillRect(x * cell, y * cell, cell, cell);
            }
        }
    }
    context.font = '12px system-ui, sans-serif';
    for (const marker of markers) {
        const cx = (marker.x + 0.5) * cell;
        const cy = (marker.y + 0.5) * cell;
        const isCast = marker.castMemberId !== null;
        context.fillStyle = isCast ? '#2563eb' : '#e67e22';
        context.beginPath();
        context.arc(cx, cy, withLabels ? 6 : 4, 0, Math.PI * 2);
        context.fill();
        if (!withLabels) {
            continue;
        }
        const label = isCast ? marker.castMemberName : marker.propTitle;
        context.fillStyle = 'rgba(255, 255, 255, 0.85)';
        const width = context.measureText(label).width;
        context.fillRect(cx + 8, cy - 9, width + 6, 16);
        context.fillStyle = '#111';
        context.fillText(label, cx + 11, cy + 3);
    }
}

function placeMarker(editor, x, y) {
    if (!editor.target) {
        showError(new ApiError(0, 'Alege mai întâi ce marchezi (recuzită sau personaj).'));
        return;
    }
    const [kind, id] = editor.target.split(':');
    const body = { x, y };
    body[kind === 'prop' ? 'propId' : 'castMemberId'] = Number(id);
    run(() => api('POST', '/shots/' + editor.shotId + '/markers', body));
}

function renderEditor() {
    const editor = state.editor;
    const shot = findShot(editor.shotId);
    const canvas = el('canvas', {
        id: 'sketch-canvas',
        width: Grid.WIDTH * CELL,
        height: Grid.HEIGHT * CELL,
        class: 'sketch tool-' + editor.tool
    });
    drawCanvas(canvas, editor, shot);

    canvas.addEventListener('pointerdown', event => {
        const [x, y] = cellAt(canvas, event);
        if (editor.tool === 'marker') {
            placeMarker(editor, Math.min(Math.max(x, 0), Grid.WIDTH - 1), Math.min(Math.max(y, 0), Grid.HEIGHT - 1));
            return;
        }
        canvas.setPointerCapture(event.pointerId);
        pushUndo(editor);
        editor.stroke = [x, y];
        Grid.paint(editor.bits, x, y, editor.size, editor.tool === 'brush');
        editor.dirty = true;
        drawCanvas(canvas, editor, shot);
    });
    canvas.addEventListener('pointermove', event => {
        if (!editor.stroke) {
            return;
        }
        const [x, y] = cellAt(canvas, event);
        for (const [cx, cy] of Grid.line(editor.stroke[0], editor.stroke[1], x, y)) {
            Grid.paint(editor.bits, cx, cy, editor.size, editor.tool === 'brush');
        }
        editor.stroke = [x, y];
        drawCanvas(canvas, editor, shot);
    });

    const toolButton = (tool, label) => el('button', {
        type: 'button',
        class: editor.tool === tool ? 'tool active' : 'tool',
        onclick: () => {
            editor.tool = tool;
            render();
        }
    }, label);

    const sizeSelect = el('select', {
        onchange: event => {
            editor.size = Number(event.target.value);
        }
    },
    el('option', { value: '1', selected: editor.size === 1 }, '1 celulă'),
    el('option', { value: '3', selected: editor.size === 3 }, '3×3'));

    const targetSelect = el('select', {
        onchange: event => {
            editor.target = event.target.value;
        }
    },
    el('option', { value: '' }, '— marchează —'),
    el('optgroup', { label: 'Recuzită' },
        state.props.map(prop => el('option', { value: 'prop:' + prop.id, selected: editor.target === 'prop:' + prop.id },
            prop.title + (prop.type === 'BACKGROUND' ? ' (fundal)' : '')))),
    el('optgroup', { label: 'Personaje' },
        state.cast.map(member => el('option', { value: 'cast:' + member.id, selected: editor.target === 'cast:' + member.id },
            member.name))));

    return el('section', { class: 'card editor' },
        el('div', { class: 'scene-head' },
            el('h3', {}, 'Editor cadru: ' + shot.title),
            el('button', { class: 'ghost', title: 'Închide', onclick: closeEditor }, '✕')),
        el('div', { class: 'toolbar' },
            toolButton('brush', 'Pensulă'),
            toolButton('eraser', 'Radieră'),
            toolButton('marker', 'Marker'),
            editor.tool === 'marker' ? targetSelect : sizeSelect,
            el('button', {
                type: 'button',
                class: 'secondary',
                disabled: editor.undo.length === 0,
                onclick: () => {
                    editor.bits = editor.undo.pop();
                    editor.dirty = true;
                    render();
                }
            }, 'Anulează'),
            el('button', {
                type: 'button',
                class: 'secondary',
                onclick: () => {
                    pushUndo(editor);
                    editor.bits = Grid.empty();
                    editor.dirty = true;
                    render();
                }
            }, 'Golește'),
            el('button', {
                type: 'button',
                id: 'save-sketch',
                onclick: () => run(async () => {
                    await api('PUT', '/shots/' + editor.shotId + '/sketch', { bits: Grid.toBase64(editor.bits) });
                    editor.dirty = false;
                })
            }, 'Salvează'),
            shot.hasSketch
                ? el('button', {
                    type: 'button',
                    class: 'danger',
                    onclick: () => {
                        if (confirm('Ștergi schița salvată a cadrului?')) {
                            run(async () => {
                                await api('DELETE', '/shots/' + editor.shotId + '/sketch');
                                editor.bits = Grid.empty();
                                editor.undo = [];
                                editor.dirty = false;
                            });
                        }
                    }
                }, 'Șterge schița')
                : null,
            el('span', { id: 'sketch-status', class: editor.dirty ? 'status dirty' : 'status' },
                (editor.dirty ? 'nesalvat' : 'salvat') + ' · ' + Grid.blackCount(editor.bits) + ' celule')),
        canvas,
        el('h4', {}, 'Markere'),
        shot.markers.length
            ? el('table', {}, shot.markers.map(marker => el('tr', {},
                el('td', {}, marker.castMemberId !== null ? marker.castMemberName : marker.propTitle),
                el('td', { class: 'muted' }, marker.castMemberId !== null ? 'personaj' : 'recuzită'),
                el('td', { class: 'num' }, '(' + marker.x + ', ' + marker.y + ')'),
                el('td', { class: 'num' }, el('button', {
                    class: 'ghost',
                    title: 'Șterge markerul',
                    onclick: () => run(() => api('DELETE', '/markers/' + marker.id))
                }, '✕')))))
            : el('p', { class: 'empty' }, 'Niciun marker. Alege „Marker”, apoi ce marchezi, și dă click pe desen.'));
}

window.addEventListener('pointerup', () => {
    if (state.editor && state.editor.stroke) {
        state.editor.stroke = null;
        if (refreshPending) {
            refreshPending = false;
            refresh().catch(showError);
        } else {
            render();
        }
    }
});

let refreshTimer = null;
let refreshPending = false;

function isBusy() {
    const active = document.activeElement;
    const typing = active && active.tagName === 'INPUT' && active.value !== '';
    const drawing = state.editor && state.editor.stroke;
    return typing || drawing;
}

function scheduleRefresh() {
    if (isBusy()) {
        refreshPending = true;
        return;
    }
    clearTimeout(refreshTimer);
    refreshTimer = setTimeout(() => refresh().catch(showError), 150);
}

document.addEventListener('focusout', () => {
    setTimeout(() => {
        if (refreshPending && !isBusy()) {
            refreshPending = false;
            refresh().catch(showError);
        }
    }, 0);
});

function connectEvents() {
    const live = document.getElementById('live');
    const source = new EventSource('/events');
    source.onopen = () => {
        live.textContent = 'live';
        live.className = 'live on';
    };
    source.onerror = () => {
        live.textContent = 'offline';
        live.className = 'live off';
    };
    source.addEventListener('changed', scheduleRefresh);
}

window.addEventListener('beforeunload', event => {
    if (state.editor && state.editor.dirty) {
        event.preventDefault();
        event.returnValue = '';
    }
});

document.getElementById('film-form').addEventListener('submit', event => {
    event.preventDefault();
    const form = event.target;
    const values = formValues(form);
    run(async () => {
        const film = await api('POST', '/films', {
            title: values.title,
            budgetCap: optionalNumber(values.budgetCap)
        });
        state.filmId = film.id;
        form.reset();
    });
});

refresh().catch(showError);
connectEvents();

const CELL = 5;
const THUMB = 2;

let refreshTimer = null;
let refreshPending = false;

const state = {
    route: { view: 'home' },
    films: [],
    storyboard: null,
    props: [],
    cast: [],
    summary: null,
    shot: null,
    editor: null
};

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

function iconButton(name, label, onclick, extraClass) {
    return el('button', {
        type: 'button',
        class: 'icon-btn' + (extraClass ? ' ' + extraClass : ''),
        title: label,
        'aria-label': label,
        onclick
    }, icon(name));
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
    box.replaceChildren(el('div', { class: 'error-text' }, el('strong', {}, error.message), details),
        iconButton('close', 'Închide mesajul', clearError));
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
    await refresh().catch(showError);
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
    return minutes + ':' + String(seconds % 60).padStart(2, '0');
}

function parseRoute() {
    const parts = location.hash.replace(/^#\/?/, '').split('/').filter(Boolean);
    if (parts[0] === 'film' && parts[1]) {
        const filmId = Number(parts[1]);
        if (parts[2] === 'shot' && parts[3]) {
            return { view: 'shot', filmId, shotId: Number(parts[3]) };
        }
        return { view: 'film', filmId, mode: parts[2] === 'storyboard' ? 'storyboard' : 'edit' };
    }
    return { view: 'home' };
}

function go(hash) {
    if (location.hash === hash) {
        refresh().catch(showError);
    } else {
        location.hash = hash;
    }
}

function filmHash(filmId, mode) {
    return '#/film/' + filmId + (mode === 'storyboard' ? '/storyboard' : '');
}

function shotHash(filmId, shotId) {
    return '#/film/' + filmId + '/shot/' + shotId;
}

let currentHash = location.hash;

window.addEventListener('hashchange', () => {
    if (state.editor && state.editor.dirty && !confirm('Ai modificări nesalvate în schiță. Renunți la ele?')) {
        history.replaceState(null, '', currentHash);
        return;
    }
    currentHash = location.hash;
    clearError();
    refresh().catch(showError);
});

async function refresh(options) {
    const background = options && options.background;
    refreshPending = false;
    clearTimeout(refreshTimer);
    const route = parseRoute();
    state.route = route;
    state.films = await api('GET', '/films');
    if (route.view !== 'home') {
        if (!state.films.some(film => film.id === route.filmId)) {
            location.hash = '#/';
            return;
        }
        const id = route.filmId;
        [state.storyboard, state.props, state.cast, state.summary] = await Promise.all([
            api('GET', '/films/' + id + '/storyboard'),
            api('GET', '/films/' + id + '/props'),
            api('GET', '/films/' + id + '/cast'),
            api('GET', '/films/' + id + '/summary')
        ]);
    }
    if (route.view === 'shot') {
        if (!findFrame(route.shotId)) {
            state.editor = null;
            location.hash = filmHash(route.filmId);
            return;
        }
        state.shot = await api('GET', '/shots/' + route.shotId);
        if (!state.editor || state.editor.shotId !== route.shotId) {
            await openEditor(route.shotId);
        }
    } else {
        state.editor = null;
        state.shot = null;
    }
    if (background && isBusy()) {
        refreshPending = true;
        return;
    }
    render();
}

function render() {
    const app = document.getElementById('app');
    const route = state.route;
    let view;
    if (route.view === 'home') {
        view = renderHome();
    } else if (route.view === 'shot') {
        view = renderEditorPage();
    } else {
        view = renderFilmPage();
    }
    app.replaceChildren(view);
}

function findFrame(shotId) {
    if (!state.storyboard) {
        return null;
    }
    for (const scene of state.storyboard.scenes) {
        const index = scene.frames.findIndex(frame => frame.shotId === shotId);
        if (index >= 0) {
            return { scene, frame: scene.frames[index], index };
        }
    }
    return null;
}

function allFrames() {
    return state.storyboard ? state.storyboard.scenes.flatMap(scene => scene.frames) : [];
}

function renderHome() {
    return el('section', { class: 'home' },
        el('h1', { class: 'page-title' }, 'Filme'),
        el('div', { class: 'reels' },
            state.films.map(film => el('a', { class: 'reel', href: filmHash(film.id) },
                el('div', { class: 'reel-strip' },
                    el('span', { class: 'reel-title' }, film.title)),
                el('div', { class: 'reel-info' },
                    film.description ? el('p', {}, film.description) : null,
                    el('p', { class: 'muted' },
                        film.budgetCap === null ? 'Fără plafon de buget' : 'Plafon buget ' + money(film.budgetCap))))),
            renderFilmForm()),
        renderImport());
}

function renderImport() {
    const input = el('input', {
        type: 'file',
        accept: 'application/json,.json',
        class: 'visually-hidden',
        id: 'import-file',
        onchange: event => {
            const file = event.target.files[0];
            if (!file) {
                return;
            }
            run(async () => {
                let data;
                try {
                    data = JSON.parse(await file.text());
                } catch (error) {
                    throw new ApiError(0, 'Fișierul „' + file.name + '” nu este un export de film valid.');
                }
                const film = await api('POST', '/films/import', data);
                go(filmHash(film.id));
            });
        }
    });
    return el('div', { class: 'import' },
        input,
        el('label', { for: 'import-file', class: 'import-label' }, icon('upload'), 'Importă un film exportat (.json)'));
}

function renderFilmForm() {
    return el('form', {
        class: 'reel new-reel',
        onsubmit: event => {
            event.preventDefault();
            const values = formValues(event.target);
            run(async () => {
                const film = await api('POST', '/films', {
                    title: values.title,
                    budgetCap: optionalNumber(values.budgetCap)
                });
                go(filmHash(film.id));
            });
        }
    },
    el('h2', {}, 'Film nou'),
    el('label', {}, 'Titlu', el('input', { name: 'title', required: true })),
    el('label', {}, 'Plafon buget, RON (opțional)',
        el('input', { name: 'budgetCap', type: 'number', min: '0', step: '0.01' })),
    el('button', { type: 'submit', class: 'primary' }, icon('add'), 'Creează filmul'));
}

function renderFilmPage() {
    const board = state.storyboard;
    const film = state.films.find(f => f.id === state.route.filmId);
    const mode = state.route.mode;
    return el('section', { class: 'film-page' },
        el('div', { class: 'page-head' },
            el('a', { class: 'back', href: '#/', title: 'Înapoi la filme', 'aria-label': 'Înapoi la filme' }, icon('arrow_back')),
            el('div', { class: 'page-head-text' },
                el('h1', { class: 'page-title' }, board.filmTitle),
                el('p', { class: 'muted' }, board.scenes.length + ' scene, ' + board.totalFrames + ' cadre'
                    + (film && film.budgetCap !== null ? ', plafon ' + money(film.budgetCap) : ''))),
            el('nav', { class: 'mode-switch', 'aria-label': 'Mod de afișare' },
                el('a', { href: filmHash(board.filmId), class: mode === 'edit' ? 'active' : '' }, icon('edit_note'), 'Editare'),
                el('a', { href: filmHash(board.filmId, 'storyboard'), class: mode === 'storyboard' ? 'active' : '' },
                    icon('view_carousel'), 'Storyboard')),
            el('a', {
                class: 'icon-btn',
                href: '/films/' + board.filmId + '/export',
                download: 'film-' + board.filmId + '.json',
                title: 'Exportă filmul',
                'aria-label': 'Exportă filmul'
            }, icon('download')),
            iconButton('delete', 'Șterge filmul', () => {
                if (confirm('Ștergi filmul „' + board.filmTitle + '” cu tot conținutul?')) {
                    run(async () => {
                        await api('DELETE', '/films/' + board.filmId);
                        go('#/');
                    });
                }
            }, 'danger')),
        mode === 'storyboard'
            ? renderStoryboard()
            : el('div', { class: 'film-layout' },
                el('div', { class: 'scenes' },
                    board.scenes.map(renderSceneStrip),
                    renderSceneForm(board.filmId)),
                el('aside', { class: 'sheets' },
                    renderSummary(),
                    renderProps(board.filmId),
                    renderCast(board.filmId))));
}

function sketchCanvas(frame, cell, withLabels) {
    const canvas = el('canvas', { width: Grid.WIDTH * cell, height: Grid.HEIGHT * cell });
    const bits = frame.sketchBits ? Grid.fromBase64(frame.sketchBits) : Grid.empty();
    drawGrid(canvas, bits, frame.markers, cell, withLabels);
    return [canvas, frame.sketchBits ? null : el('span', { class: 'no-sketch' }, 'fără schiță')];
}

function renderSceneStrip(scene) {
    const filmId = state.storyboard.filmId;
    return el('section', { class: 'scene' },
        el('div', { class: 'scene-head' },
            el('h2', {}, el('span', { class: 'scene-number' }, scene.number), scene.title),
            iconButton('delete', 'Șterge scena', () => {
                if (confirm('Ștergi scena „' + scene.title + '” cu toate cadrele ei?')) {
                    run(() => api('DELETE', '/scenes/' + scene.sceneId));
                }
            }, 'small')),
        scene.description ? el('p', { class: 'scene-description' }, scene.description) : null,
        el('div', { class: 'filmstrip' },
            el('div', { class: 'frames' },
                scene.frames.map(frame => el('a', {
                    class: 'frame',
                    href: shotHash(filmId, frame.shotId),
                    title: 'Editează cadrul „' + frame.title + '”',
                    'data-shot': frame.shotId
                },
                el('div', { class: 'frame-image' }, sketchCanvas(frame, THUMB, false)),
                el('div', { class: 'frame-caption' },
                    el('span', { class: 'frame-title' }, frame.title),
                    el('span', {}, frame.durationSec + 's')))),
                renderShotForm(scene))));
}

function renderShotForm(scene) {
    return el('form', {
        class: 'frame new-frame',
        onsubmit: event => {
            event.preventDefault();
            const values = formValues(event.target);
            run(() => api('POST', '/scenes/' + scene.sceneId + '/shots', {
                title: values.title,
                durationSec: optionalNumber(values.durationSec) || 0
            }));
        }
    },
    el('input', { name: 'title', placeholder: 'Titlu cadru', 'aria-label': 'Titlu cadru nou', required: true }),
    el('div', { class: 'new-frame-row' },
        el('input', { name: 'durationSec', type: 'number', min: '1', placeholder: 'sec', 'aria-label': 'Durata în secunde', required: true }),
        el('button', { type: 'submit', class: 'icon-btn light', title: 'Adaugă cadrul', 'aria-label': 'Adaugă cadrul' }, icon('add'))));
}

function renderSceneForm(filmId) {
    return el('form', {
        class: 'new-scene',
        onsubmit: event => {
            event.preventDefault();
            const values = formValues(event.target);
            run(() => api('POST', '/films/' + filmId + '/scenes', {
                title: values.title,
                description: values.description || null
            }));
        }
    },
    el('input', { name: 'title', placeholder: 'Titlul scenei noi', 'aria-label': 'Titlul scenei noi', required: true }),
    el('input', { name: 'description', placeholder: 'Descriere (opțional)', 'aria-label': 'Descrierea scenei' }),
    el('button', { type: 'submit', class: 'primary' }, icon('add'), 'Adaugă scena'));
}

function renderStoryboard() {
    const board = state.storyboard;
    if (!board.scenes.length) {
        return el('p', { class: 'empty' }, 'Filmul nu are încă scene. Adaugă-le din modul Editare.');
    }
    return el('div', { class: 'board' }, board.scenes.map(scene => el('section', { class: 'board-scene' },
        el('div', { class: 'scene-head' },
            el('h2', {}, el('span', { class: 'scene-number' }, scene.number), scene.title),
            scene.description ? el('p', { class: 'scene-description' }, scene.description) : null),
        scene.frames.length
            ? el('div', { class: 'board-row' }, scene.frames.map(frame => renderBoardFrame(scene, frame)))
            : el('p', { class: 'empty' }, 'Scena nu are cadre.'))));
}

function renderBoardFrame(scene, frame) {
    return el('article', { class: 'board-frame', 'data-shot': frame.shotId },
        el('div', { class: 'slate' },
            el('span', {}, 'Scena ', el('b', {}, scene.number)),
            el('span', {}, 'Cadrul ', el('b', {}, frame.number)),
            el('span', {}, el('b', {}, frame.durationSec), ' s')),
        el('div', { class: 'filmstrip single' },
            el('div', { class: 'frame-image' }, sketchCanvas(frame, 2, false))),
        el('h3', { class: 'board-title' }, frame.title),
        renderTexts(frame.texts, false),
        frame.cast.length ? el('p', { class: 'board-line' }, icon('person'), frame.cast.join(', ')) : null,
        frame.props.length ? el('p', { class: 'board-line' }, icon('chair'), frame.props.join(', ')) : null);
}

function renderTexts(texts, deletable) {
    if (!texts.length) {
        return null;
    }
    return el('ul', { class: 'texts' }, texts.map(text => el('li', { class: text.type === 'DIRECTION' ? 'direction' : 'dialogue' },
        el('span', {},
            text.type === 'DIALOGUE' && text.castMemberName ? el('b', {}, text.castMemberName + ': ') : null,
            text.type === 'DIALOGUE' ? '„' + text.text + '”' : text.text),
        deletable ? iconButton('close', 'Șterge textul', () => run(() => api('DELETE', '/texts/' + text.id)), 'small') : null)));
}

function renderSummary() {
    const summary = state.summary;
    const budget = summary.budget;
    let meter = null;
    if (budget.cap !== null && budget.cap > 0) {
        const ratio = Math.min(budget.total / budget.cap, 1);
        meter = el('div', { class: 'meter' + (budget.withinCap ? '' : ' over'), role: 'img',
            'aria-label': 'Buget folosit ' + Math.round(budget.total / budget.cap * 100) + '%' },
        el('div', { class: 'meter-fill', style: 'width:' + (ratio * 100) + '%' }));
    }
    return el('section', { class: 'sheet' },
        el('h2', {}, 'Fișa filmului'),
        el('dl', { class: 'facts' },
            el('div', {}, el('dt', {}, 'Durată totală'), el('dd', { id: 'summary-runtime' }, duration(summary.runtime.totalSec))),
            el('div', {}, el('dt', {}, 'Buget recuzită'),
                el('dd', { id: 'summary-budget' }, Number(budget.total).toFixed(2), el('small', {}, ' RON')))),
        meter,
        budget.cap !== null ? el('p', { class: 'meter-caption muted' }, 'din plafonul de ' + money(budget.cap)) : null,
        budget.withinCap === false ? el('p', { class: 'warn' }, 'Bugetul depășește plafonul.') : null,
        budget.props.length
            ? el('table', {},
                el('tr', {}, el('th', {}, 'Obiect'), el('th', { class: 'num' }, 'Buc.'), el('th', { class: 'num' }, 'Cost')),
                budget.props.map(prop => el('tr', {},
                    el('td', {}, prop.title),
                    el('td', { class: 'num' }, prop.quantity),
                    el('td', { class: 'num' }, money(prop.cost)))))
            : null,
        budget.unusedProps.length ? el('p', { class: 'muted' }, 'Nefolosite: ' + budget.unusedProps.join(', ')) : null,
        summary.cast.length
            ? el('table', {},
                el('tr', {}, el('th', {}, 'Personaj'), el('th', { class: 'num' }, 'Replici'), el('th', { class: 'num' }, 'Cadre')),
                summary.cast.map(member => el('tr', {},
                    el('td', {}, member.name),
                    el('td', { class: 'num' }, member.lines),
                    el('td', { class: 'num' }, member.shots))))
            : null);
}

function renderProps(filmId) {
    return el('section', { class: 'sheet' },
        el('h2', {}, 'Recuzită'),
        state.props.length
            ? el('ul', { class: 'catalog' }, state.props.map(prop => el('li', {},
                icon(prop.type === 'BACKGROUND' ? 'landscape' : 'chair'),
                el('span', { class: 'catalog-name' }, prop.title,
                    prop.details ? el('small', {}, prop.details) : null),
                el('span', { class: 'num' }, money(prop.price)),
                iconButton('close', 'Șterge „' + prop.title + '”', () => run(() => api('DELETE', '/props/' + prop.id)), 'small'))))
            : el('p', { class: 'empty' }, 'Adaugă obiectele și fundalurile de care ai nevoie.'),
        el('form', {
            class: 'stack',
            onsubmit: event => {
                event.preventDefault();
                const values = formValues(event.target);
                run(() => api('POST', '/films/' + filmId + '/props', {
                    title: values.title,
                    details: values.details || null,
                    price: optionalNumber(values.price),
                    type: values.type
                }));
            }
        },
        el('div', { class: 'row' },
            el('input', { name: 'title', placeholder: 'Obiect', 'aria-label': 'Numele obiectului', required: true }),
            el('input', { name: 'price', type: 'number', min: '0', step: '0.01', placeholder: 'Preț', 'aria-label': 'Preț', required: true })),
        el('div', { class: 'row' },
            el('select', { name: 'type', 'aria-label': 'Tip' },
                el('option', { value: 'PROP' }, 'Obiect'),
                el('option', { value: 'BACKGROUND' }, 'Fundal')),
            el('input', { name: 'details', placeholder: 'Detalii', 'aria-label': 'Detalii' }),
            el('button', { type: 'submit', class: 'icon-btn', title: 'Adaugă în recuzită', 'aria-label': 'Adaugă în recuzită' }, icon('add')))));
}

function renderCast(filmId) {
    return el('section', { class: 'sheet' },
        el('h2', {}, 'Personaje'),
        state.cast.length
            ? el('ul', { class: 'catalog' }, state.cast.map(member => el('li', {},
                icon('person'),
                el('span', { class: 'catalog-name' }, member.name),
                iconButton('close', 'Șterge „' + member.name + '”', () => run(() => api('DELETE', '/cast/' + member.id)), 'small'))))
            : el('p', { class: 'empty' }, 'Adaugă personajele filmului.'),
        el('form', {
            class: 'row',
            onsubmit: event => {
                event.preventDefault();
                const values = formValues(event.target);
                run(() => api('POST', '/films/' + filmId + '/cast', { name: values.name }));
            }
        },
        el('input', { name: 'name', placeholder: 'Nume', 'aria-label': 'Numele personajului', required: true }),
        el('button', { type: 'submit', class: 'icon-btn', title: 'Adaugă personajul', 'aria-label': 'Adaugă personajul' }, icon('add'))));
}

async function openEditor(shotId) {
    const editor = { shotId, bits: Grid.empty(), undo: [], tool: 'brush', size: 1, target: '', dirty: false, stroke: null, textKind: 'directions' };
    state.editor = editor;
    try {
        const sketch = await api('GET', '/shots/' + shotId + '/sketch');
        editor.bits = Grid.fromBase64(sketch.bits);
    } catch (error) {
        if (error.status !== 404) {
            showError(error);
        }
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

function drawGrid(canvas, bits, markers, cell, withLabels) {
    const context = canvas.getContext('2d');
    context.fillStyle = '#fbfcfc';
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.fillStyle = '#221f1c';
    for (let y = 0; y < Grid.HEIGHT; y++) {
        for (let x = 0; x < Grid.WIDTH; x++) {
            if (Grid.get(bits, x, y)) {
                context.fillRect(x * cell, y * cell, cell, cell);
            }
        }
    }
    context.font = '600 13px Archivo, system-ui, sans-serif';
    for (const marker of markers) {
        const cx = (marker.x + 0.5) * cell;
        const cy = (marker.y + 0.5) * cell;
        const isCast = marker.castMemberId !== null;
        context.fillStyle = isCast ? '#2f6db5' : '#b8610f';
        context.beginPath();
        context.arc(cx, cy, withLabels ? 7 : Math.max(2, cell * 2), 0, Math.PI * 2);
        context.fill();
        if (!withLabels) {
            continue;
        }
        const label = isCast ? marker.castMemberName : marker.propTitle;
        const width = context.measureText(label).width;
        context.fillStyle = 'rgba(251, 252, 252, 0.9)';
        context.fillRect(cx + 10, cy - 10, width + 8, 19);
        context.fillStyle = '#221f1c';
        context.fillText(label, cx + 14, cy + 4);
    }
}

function placeMarker(editor, x, y) {
    if (!editor.target) {
        showError(new ApiError(0, 'Alege din dreapta ce marchezi: un obiect sau un personaj.'));
        return;
    }
    const [kind, id] = editor.target.split(':');
    const body = { x, y };
    body[kind === 'prop' ? 'propId' : 'castMemberId'] = Number(id);
    run(() => api('POST', '/shots/' + editor.shotId + '/markers', body));
}

function toolButton(editor, tool, name, label) {
    return el('button', {
        type: 'button',
        class: 'icon-btn tool' + (editor.tool === tool ? ' active' : ''),
        title: label,
        'aria-label': label,
        'aria-pressed': String(editor.tool === tool),
        'data-tool': tool,
        onclick: () => {
            editor.tool = tool;
            render();
        }
    }, icon(name));
}

function sizeButton(editor, size, label) {
    return el('button', {
        type: 'button',
        class: 'icon-btn tool size' + (editor.size === size ? ' active' : ''),
        title: label,
        'aria-label': label,
        'aria-pressed': String(editor.size === size),
        'data-size': size,
        onclick: () => {
            editor.size = size;
            render();
        }
    }, el('span', { class: 'swatch', style: 'width:' + (size * CELL) + 'px;height:' + (size * CELL) + 'px' }));
}

function renderEditorPage() {
    const editor = state.editor;
    const shot = state.shot;
    const board = state.storyboard;
    const found = findFrame(shot.id);
    const frames = allFrames();
    const position = frames.findIndex(frame => frame.shotId === shot.id);
    const previous = frames[position - 1];
    const next = frames[position + 1];

    const canvas = el('canvas', {
        id: 'sketch-canvas',
        width: Grid.WIDTH * CELL,
        height: Grid.HEIGHT * CELL,
        class: 'sketch tool-' + editor.tool
    });
    drawGrid(canvas, editor.bits, shot.markers, CELL, true);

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
        drawGrid(canvas, editor.bits, shot.markers, CELL, true);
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
        drawGrid(canvas, editor.bits, shot.markers, CELL, true);
    });

    const drawingTool = editor.tool !== 'marker';

    return el('section', { class: 'editor-page' },
        el('div', { class: 'page-head' },
            el('a', { class: 'back', href: filmHash(board.filmId), title: 'Înapoi la film', 'aria-label': 'Înapoi la film' }, icon('arrow_back')),
            el('div', { class: 'page-head-text' },
                el('p', { class: 'muted' }, board.filmTitle + ', scena ' + found.scene.number + ': ' + found.scene.title),
                el('h1', { class: 'page-title' }, shot.title)),
            el('div', { class: 'slate' },
                el('span', {}, 'Cadrul ', el('b', {}, position + 1), ' din ' + frames.length),
                el('span', {}, el('b', {}, shot.durationSec), ' s')),
            previous
                ? el('a', { class: 'icon-btn', href: shotHash(board.filmId, previous.shotId), title: 'Cadrul anterior', 'aria-label': 'Cadrul anterior' }, icon('chevron_left'))
                : el('span', { class: 'icon-btn disabled', 'aria-hidden': 'true' }, icon('chevron_left')),
            next
                ? el('a', { class: 'icon-btn', href: shotHash(board.filmId, next.shotId), title: 'Cadrul următor', 'aria-label': 'Cadrul următor' }, icon('chevron_right'))
                : el('span', { class: 'icon-btn disabled', 'aria-hidden': 'true' }, icon('chevron_right')),
            iconButton('delete', 'Șterge cadrul', () => {
                if (confirm('Ștergi cadrul „' + shot.title + '” cu schița și textele lui?')) {
                    editor.dirty = false;
                    run(async () => {
                        await api('DELETE', '/shots/' + shot.id);
                        go(filmHash(board.filmId));
                    });
                }
            }, 'danger')),
        el('div', { class: 'editor-layout' },
            el('div', { class: 'toolbar', role: 'toolbar', 'aria-label': 'Unelte de desen' },
                toolButton(editor, 'brush', 'brush', 'Pensulă'),
                toolButton(editor, 'eraser', 'ink_eraser', 'Radieră'),
                toolButton(editor, 'marker', 'location_on', 'Marker'),
                el('span', { class: 'toolbar-gap' }),
                drawingTool ? sizeButton(editor, 1, 'Grosime: o celulă') : null,
                drawingTool ? sizeButton(editor, 3, 'Grosime: 3×3 celule') : null,
                drawingTool ? el('span', { class: 'toolbar-gap' }) : null,
                el('button', {
                    type: 'button',
                    class: 'icon-btn',
                    title: 'Anulează ultima tușă',
                    'aria-label': 'Anulează ultima tușă',
                    disabled: editor.undo.length === 0,
                    onclick: () => {
                        editor.bits = editor.undo.pop();
                        editor.dirty = true;
                        render();
                    }
                }, icon('undo')),
                iconButton('delete_sweep', 'Golește desenul', () => {
                    pushUndo(editor);
                    editor.bits = Grid.empty();
                    editor.dirty = true;
                    render();
                }),
                el('span', { class: 'toolbar-gap' }),
                el('button', {
                    type: 'button',
                    id: 'save-sketch',
                    class: 'icon-btn save' + (editor.dirty ? ' pending' : ''),
                    title: 'Salvează schița',
                    'aria-label': 'Salvează schița',
                    onclick: () => run(async () => {
                        await api('PUT', '/shots/' + editor.shotId + '/sketch', { bits: Grid.toBase64(editor.bits) });
                        editor.dirty = false;
                    })
                }, icon('save')),
                shot.hasSketch
                    ? iconButton('hide_image', 'Șterge schița salvată', () => {
                        if (confirm('Ștergi schița salvată a cadrului?')) {
                            run(async () => {
                                await api('DELETE', '/shots/' + editor.shotId + '/sketch');
                                editor.bits = Grid.empty();
                                editor.undo = [];
                                editor.dirty = false;
                            });
                        }
                    }, 'danger')
                    : null),
            el('div', { class: 'stage' },
                el('div', { class: 'filmstrip single large' }, el('div', { class: 'frame-image' }, canvas)),
                el('p', { id: 'sketch-status', class: editor.dirty ? 'status dirty' : 'status' },
                    (editor.dirty ? 'nesalvat' : 'salvat') + ', ' + Grid.blackCount(editor.bits) + ' celule desenate')),
            el('aside', { class: 'sheets' },
                renderMarkerPalette(editor, shot),
                renderShotTexts(editor, shot))));
}

function renderMarkerPalette(editor, shot) {
    const chip = (target, iconName, label) => el('button', {
        type: 'button',
        class: 'chip' + (editor.target === target ? ' active' : ''),
        'aria-pressed': String(editor.target === target),
        onclick: () => {
            editor.target = target;
            editor.tool = 'marker';
            render();
        }
    }, icon(iconName), label);

    return el('section', { class: 'sheet' },
        el('h2', {}, 'Markere'),
        state.props.length || state.cast.length
            ? el('div', { class: 'chips' },
                state.props.map(prop => chip('prop:' + prop.id, prop.type === 'BACKGROUND' ? 'landscape' : 'chair', prop.title)),
                state.cast.map(member => chip('cast:' + member.id, 'person', member.name)))
            : el('p', { class: 'empty' }, 'Adaugă recuzită sau personaje din pagina filmului.'),
        el('p', { class: 'hint' }, 'Alege un obiect sau un personaj, apoi dă click pe desen.'),
        shot.markers.length
            ? el('ul', { class: 'catalog' }, shot.markers.map(marker => el('li', {},
                icon(markerIcon(marker)),
                el('span', { class: 'catalog-name' }, marker.castMemberId !== null ? marker.castMemberName : marker.propTitle),
                el('span', { class: 'num muted' }, marker.x + ', ' + marker.y),
                iconButton('close', 'Șterge markerul', () => run(() => api('DELETE', '/markers/' + marker.id)), 'small'))))
            : null);
}

function markerIcon(marker) {
    if (marker.castMemberId !== null) {
        return 'person';
    }
    const prop = state.props.find(p => p.id === marker.propId);
    return prop && prop.type === 'BACKGROUND' ? 'landscape' : 'chair';
}

function renderShotTexts(editor, shot) {
    const isDialogue = editor.textKind === 'dialogue';
    const kindButton = (kind, label) => el('button', {
        type: 'button',
        class: 'segment' + (editor.textKind === kind ? ' active' : ''),
        'aria-pressed': String(editor.textKind === kind),
        onclick: () => {
            editor.textKind = kind;
            render();
        }
    }, label);

    return el('section', { class: 'sheet' },
        el('h2', {}, 'Indicații și replici'),
        renderTexts(shot.texts, true) || el('p', { class: 'empty' }, 'Cadrul nu are încă texte.'),
        el('form', {
            class: 'stack',
            onsubmit: event => {
                event.preventDefault();
                const values = formValues(event.target);
                const body = isDialogue
                    ? { text: values.text, castMemberId: optionalNumber(values.castMemberId) }
                    : { text: values.text };
                run(() => api('POST', '/shots/' + shot.id + '/' + editor.textKind, body));
            }
        },
        el('div', { class: 'segments' }, kindButton('directions', 'Indicație'), kindButton('dialogue', 'Replică')),
        isDialogue
            ? el('select', { name: 'castMemberId', 'aria-label': 'Cine vorbește' },
                el('option', { value: '' }, 'Fără personaj'),
                state.cast.map(member => el('option', { value: member.id }, member.name)))
            : null,
        el('textarea', { name: 'text', rows: '2', placeholder: isDialogue ? 'Ce spune personajul' : 'Ce se întâmplă în cadru', 'aria-label': 'Text', required: true }),
        el('button', { type: 'submit', class: 'primary' }, icon('add'), isDialogue ? 'Adaugă replica' : 'Adaugă indicația')));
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

window.addEventListener('beforeunload', event => {
    if (state.editor && state.editor.dirty) {
        event.preventDefault();
        event.returnValue = '';
    }
});

function isBusy() {
    const active = document.activeElement;
    const typing = active && ['INPUT', 'TEXTAREA', 'SELECT'].includes(active.tagName);
    const drawing = state.editor && state.editor.stroke;
    return typing || drawing;
}

function scheduleRefresh() {
    if (isBusy()) {
        refreshPending = true;
        return;
    }
    clearTimeout(refreshTimer);
    refreshTimer = setTimeout(() => {
        if (isBusy()) {
            refreshPending = true;
            return;
        }
        refresh({ background: true }).catch(showError);
    }, 150);
}

document.addEventListener('focusout', event => {
    const next = event.relatedTarget;
    if (next && next.closest && next.closest('form, button, a, select')) {
        return;
    }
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

refresh().catch(showError);
connectEvents();

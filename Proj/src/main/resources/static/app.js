const state = {
    films: [],
    filmId: null,
    film: null,
    props: [],
    cast: [],
    summary: null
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

class ApiError extends Error {
    constructor(message, usedIn) {
        super(message);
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
        throw new ApiError(message, data && data.usedIn);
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
    } else {
        const id = state.filmId;
        [state.film, state.props, state.cast, state.summary] = await Promise.all([
            api('GET', '/films/' + id),
            api('GET', '/films/' + id + '/props'),
            api('GET', '/films/' + id + '/cast'),
            api('GET', '/films/' + id + '/summary')
        ]);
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
                state.filmId = film.id;
                run(async () => {});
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
            el('button', {
                class: 'danger',
                onclick: () => {
                    if (confirm('Ștergi filmul „' + film.title + '” cu tot conținutul?')) {
                        run(() => api('DELETE', '/films/' + film.id));
                    }
                }
            }, 'Șterge filmul')),
        el('div', { class: 'columns' },
            el('div', { class: 'column' },
                film.scenes.map((scene, index) => renderScene(scene, index)),
                renderSceneForm(film)),
            el('div', { class: 'column' },
                renderSummary(),
                renderProps(film),
                renderCast(film))));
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
        scene.elements.length
            ? el('ol', { class: 'elements' }, scene.elements.map(renderElement))
            : el('p', { class: 'empty' }, 'Scena e goală.'),
        renderElementForm(scene));
}

function renderElement(element) {
    let content;
    if (element.type === 'DIRECTION') {
        content = el('span', { class: 'el-direction' }, element.text);
    } else if (element.type === 'DIALOGUE') {
        content = el('span', {},
            element.castMemberName ? el('strong', {}, element.castMemberName + ': ') : null,
            '„' + element.text + '”');
    } else {
        content = el('span', { class: 'el-shot' },
            'Cadru: ' + element.title,
            el('span', { class: 'tag' }, element.durationSec + 's'),
            el('span', { class: 'tag' }, element.hasSketch ? 'schiță' : 'fără schiță'),
            el('span', { class: 'tag' }, element.markers.length + ' markere'));
    }
    return el('li', {},
        content,
        el('button', {
            class: 'ghost',
            title: 'Șterge',
            onclick: () => run(() => api('DELETE', '/elements/' + element.id))
        }, '✕'));
}

function renderElementForm(scene) {
    const kind = el('select', { name: 'kind' },
        el('option', { value: 'directions' }, 'Indicație'),
        el('option', { value: 'dialogue' }, 'Replică'),
        el('option', { value: 'shots' }, 'Cadru'));
    const text = el('input', { name: 'text', placeholder: 'Text' });
    const castSelect = el('select', { name: 'castMemberId' },
        el('option', { value: '' }, '(fără personaj)'),
        state.cast.map(member => el('option', { value: member.id }, member.name)));
    const title = el('input', { name: 'title', placeholder: 'Titlu cadru' });
    const seconds = el('input', { name: 'durationSec', type: 'number', min: '1', placeholder: 'Secunde' });

    function updateFields() {
        text.hidden = kind.value === 'shots';
        castSelect.hidden = kind.value !== 'dialogue';
        title.hidden = kind.value !== 'shots';
        seconds.hidden = kind.value !== 'shots';
    }
    kind.addEventListener('change', updateFields);
    updateFields();

    return el('form', {
        class: 'inline',
        onsubmit: event => {
            event.preventDefault();
            const values = formValues(event.target);
            let body;
            if (values.kind === 'shots') {
                body = { title: values.title, durationSec: optionalNumber(values.durationSec) || 0 };
            } else if (values.kind === 'dialogue') {
                body = { text: values.text, castMemberId: optionalNumber(values.castMemberId) };
            } else {
                body = { text: values.text };
            }
            run(() => api('POST', '/scenes/' + scene.id + '/' + values.kind, body));
        }
    }, kind, text, castSelect, title, seconds, el('button', { type: 'submit' }, 'Adaugă'));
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

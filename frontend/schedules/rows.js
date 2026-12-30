/** Rows of the form that can be added and removed: slots, shifts and duties. */
export function addRow(listId, templateId) {
    const row = document.querySelector(templateId).content.firstElementChild.cloneNode(true);
    document.querySelector(listId).append(row);
    return row;
}

export function rowsOf(listId) {
    return [...document.querySelectorAll(`${listId} .row`)];
}

export function valueIn(row, name) {
    return row.querySelector(`[name="${name}"]`).value;
}

export function isChecked(row, name) {
    return row.querySelector(`[name="${name}"]`).checked;
}

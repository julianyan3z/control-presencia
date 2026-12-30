/** Creates an element with text. It never inserts HTML, so names cannot inject code. */
export function element(tag, text = "", className = "") {
    const result = document.createElement(tag);
    result.textContent = text;
    result.className = className;
    return result;
}

export function fillSelect(select, items, valueOf, textOf) {
    for (const item of items) select.append(new Option(textOf(item), valueOf(item)));
}

export function showMessage(target, text, kind) {
    target.textContent = text;
    target.className = `message ${kind}`;
}

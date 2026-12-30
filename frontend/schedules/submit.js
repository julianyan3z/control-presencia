import { showMessage } from "../shared/dom.js";
import { errorText } from "../shared/errors.js";

/** Every form works the same way: save, tell the result and refresh the page data. */
export function onSubmit(form, save, successText) {
    const message = form.querySelector(".message");
    const button = form.querySelector("button:not([type])");
    form.addEventListener("submit", async event => {
        event.preventDefault();
        button.disabled = true;
        try {
            await save(form.elements);
            showMessage(message, successText, "good");
        } catch (error) {
            showMessage(message, errorText(error), "bad");
        } finally {
            button.disabled = false;
        }
    });
}

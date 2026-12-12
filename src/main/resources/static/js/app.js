document.addEventListener("DOMContentLoaded", () => {
    document.querySelectorAll("[data-confirm]").forEach((element) => {
        element.addEventListener("click", (event) => {
            const message = element.getAttribute("data-confirm") || "Are you sure you want to continue?";
            if (!window.confirm(message)) {
                event.preventDefault();
            }
        });
    });

    document.querySelectorAll(".alert").forEach((alert) => {
        window.setTimeout(() => {
            alert.style.opacity = "0";
            window.setTimeout(() => alert.remove(), 250);
        }, 4000);
    });
});

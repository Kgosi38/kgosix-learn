export async function onRequest(context) {
    const incoming = new URL(context.request.url);

    const target = new URL(
        "https://kgosix-learn.onrender.com"
    );

    target.pathname = incoming.pathname;
    target.search = incoming.search;

    const headers = new Headers(context.request.headers);

    headers.delete("host");
    headers.delete("forwarded");
    headers.delete("x-forwarded-for");
    headers.delete("x-forwarded-host");
    headers.delete("x-forwarded-proto");
    headers.delete("x-forwarded-port");

    headers.set("X-Forwarded-Host", incoming.host);
    headers.set("X-Forwarded-Proto", "https");

    try {
        const response = await fetch(target.toString(), {
            method: context.request.method,
            headers,
            body:
                context.request.method === "GET" ||
                context.request.method === "HEAD"
                    ? undefined
                    : context.request.body,
            redirect: "manual"
        });

        const result = new Response(response.body, response);

        result.headers.set("Cache-Control", "no-store");

        return result;

    } catch {
        return new Response(
            JSON.stringify({
                error: "WorkTrail server is temporarily unavailable."
            }),
            {
                status: 502,
                headers: {
                    "Content-Type": "application/json",
                    "Cache-Control": "no-store"
                }
            }
        );
    }
}
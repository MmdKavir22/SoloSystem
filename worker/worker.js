// Cloudflare Worker: Gemini proxy for Solo System.
// Settings -> Variables and Secrets: add secrets GEMINI_KEY and APP_TOKEN.
export default {
  async fetch(request, env) {
    if (request.method !== "POST") return new Response("method not allowed", { status: 405 });
    if (request.headers.get("x-app-token") !== env.APP_TOKEN)
      return new Response(JSON.stringify({ error: { message: "forbidden" } }), { status: 403 });

    const url = new URL(request.url);
    if (!url.pathname.startsWith("/v1beta/models/"))
      return new Response("not found", { status: 404 });

    url.protocol = "https:";
    url.hostname = "generativelanguage.googleapis.com";
    url.port = "";

    const headers = new Headers();
    headers.set("Content-Type", "application/json");
    headers.set("x-goog-api-key", env.GEMINI_KEY);

    return fetch(url.toString(), { method: "POST", headers, body: request.body });
  },
};

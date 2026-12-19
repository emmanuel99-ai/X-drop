
export async function onRequestPost({ request, env }) {
  try {
    if (!env.Ai || !env.SUPABASE_URL || !env.SUPABASE_ANON_KEY) {
      return Response.json(
        { error: "AI configuration is incomplete." },
        { status: 503 }
      );
    }

    const origin = request.headers.get("Origin");

    if (origin && origin !== new URL(request.url).origin) {
      return Response.json(
        { error: "Forbidden" },
        { status: 403 }
      );
    }

    const token = request.headers.get("Authorization")
      ?.replace(/^Bearer\s+/i, "");

    if (!token || token.length > 5000) {
      return Response.json(
        { error: "Please sign in first." },
        { status: 401 }
      );
    }

    const auth = await fetch(
      `${env.SUPABASE_URL}/auth/v1/user`,
      {
        headers: {
          apikey: env.SUPABASE_ANON_KEY,
          Authorization: `Bearer ${token}`
        }
      }
    );

    if (!auth.ok) {
      return Response.json(
        { error: "Invalid session. Please sign in again." },
        { status: 401 }
      );
    }

    const length = Number(
      request.headers.get("Content-Length") || 0
    );

    if (length > 24000) {
      return Response.json(
        { error: "Request too large." },
        { status: 413 }
      );
    }

    const body = await request.json();

    if (
      !Array.isArray(body.messages) ||
      body.messages.length < 1 ||
      body.messages.length > 12
    ) {
      return Response.json(
        { error: "Invalid conversation." },
        { status: 400 }
      );
    }

    const messages = body.messages.map(message => {
      if (
        !message ||
        !["user", "assistant"].includes(message.role) ||
        typeof message.content !== "string" ||
        !message.content.trim() ||
        message.content.length > 4000
      ) {
        throw new Error("Invalid message");
      }

      return {
        role: message.role,
        content: message.content.trim()
      };
    });

    const result = await env.Ai.run(
      "@cf/meta/llama-3.1-8b-instruct",
      {
        messages: [
          {
            role: "system",
            content:
              "You are X-DROP AI. Help with learning, coding, writing and everyday questions. Be accurate, clear and respectful."
          },
          ...messages
        ],
        max_tokens: 1000
      }
    );

    return Response.json(
      {
        reply:
          result.response ||
          "I couldn't generate a response. Please try again."
      },
      {
        headers: {
          "Cache-Control": "no-store"
        }
      }
    );

  } catch (error) {
    console.error(
      "X-DROP AI ERROR:",
      error?.message || error
    );

    return Response.json(
      {
        error: "X-DROP AI couldn't process that request."
      },
      {
        status: 500
      }
    );
  }
}


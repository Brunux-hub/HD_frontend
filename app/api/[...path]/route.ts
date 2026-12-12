import { NextRequest, NextResponse } from "next/server";

export const dynamic = "force-dynamic";

async function proxyRequest(
  req: NextRequest,
  context: { params: Promise<{ path: string[] }> }
) {
  const { path } = await context.params;
  const backendBase = (
    process.env.BACKEND_URL ||
    process.env.NEXT_PUBLIC_BACKEND_URL ||
    "http://localhost:8080"
  ).replace(/\/$/, "");
  const targetPath = path.join("/");
  const search = req.nextUrl.search || "";
  const targetUrl = `${backendBase}/${targetPath}${search}`;

  const headers = new Headers();
  const contentType = req.headers.get("content-type");
  if (contentType) headers.set("content-type", contentType);
  const auth = req.headers.get("authorization");
  if (auth) headers.set("authorization", auth);
  const accept = req.headers.get("accept");
  if (accept) headers.set("accept", accept);

  const init: RequestInit = {
    method: req.method,
    headers,
    cache: "no-store",
  };

  if (req.method !== "GET" && req.method !== "HEAD") {
    const bodyText = await req.text();
    if (bodyText) {
      init.body = bodyText;
    }
  }

  try {
    const res = await fetch(targetUrl, init);
    // 204/205/304 son estados "null body": el constructor de Response lanza
    // TypeError si se le pasa un cuerpo (aunque sea ""), lo que el catch
    // convertía en un 502 falso ("No se pudo conectar con el backend").
    const nullBody =
      res.status === 204 || res.status === 205 || res.status === 304;
    const resBody = nullBody ? null : await res.text();
    const headers = new Headers();
    if (!nullBody) {
      headers.set(
        "content-type",
        res.headers.get("content-type") || "application/json"
      );
    }
    return new NextResponse(resBody, { status: res.status, headers });
  } catch (err) {
    console.error("[api-proxy]", req.method, targetUrl, err);
    return NextResponse.json(
      {
        message: "No se pudo conectar con el backend",
        detail: String(err),
      },
      { status: 502 }
    );
  }
}

export {
  proxyRequest as GET,
  proxyRequest as POST,
  proxyRequest as PUT,
  proxyRequest as PATCH,
  proxyRequest as DELETE,
};

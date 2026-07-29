const apiKey = process.env.OPENAI_API_KEY ?? "";
const model = process.env.OPENAI_MODEL ?? "gpt-5.4-mini";
const proxyToken = process.env.HOBBYMATE_PROXY_TOKEN ?? "";

export default async function handleRequest(request, response) {
  if (request.method === "GET" && request.url === "/") {
    return sendHtml(response, 200, landingPage);
  }
  if (request.method === "GET" && request.url === "/health") {
    return sendJson(response, 200, {
      ok: true,
      openAiConfigured: apiKey.length > 0,
      authenticationConfigured: proxyToken.length > 0,
    });
  }
  const isVideoAnalysis =
    request.method === "POST" && request.url === "/v1/analyze-video";
  const isGuideGeneration =
    request.method === "POST" && request.url === "/v1/generate-guide";
  if (!isVideoAnalysis && !isGuideGeneration) {
    return sendJson(response, 404, { message: "Not found" });
  }
  if (proxyToken && request.headers["x-hobbymate-proxy-token"] !== proxyToken) {
    return sendJson(response, 401, { message: "Unauthorized" });
  }
  if (!apiKey) {
    return sendJson(response, 503, {
      message: "server/.env에 OPENAI_API_KEY를 설정해 주세요.",
    });
  }
  try {
    const body = await readJsonBody(request);
    if (isGuideGeneration) {
      validateGuideRequest(body);
      return sendJson(response, 200, await generateGuide(body.input));
    }
    validateVideoRequest(body);
    return sendJson(response, 200, await analyze(body));
  } catch (error) {
    return sendJson(response, error.statusCode ?? 500, {
      message: error.message ?? "OpenAI 요청을 처리하지 못했습니다.",
    });
  }
}

async function generateGuide(input) {
  return requestOpenAi({
    model,
    store: false,
    input,
    text: {
      format: {
        type: "json_schema",
        name: "weekly_roadmap",
        strict: true,
        schema: {
          type: "object",
          additionalProperties: false,
          properties: {
            title: { type: "string" },
            weeklyRoadmap: {
              type: "array",
              items: {
                type: "object",
                additionalProperties: false,
                properties: {
                  week: { type: "integer" },
                  theme: { type: "string" },
                  sessionsPerWeek: { type: "integer" },
                  minutesPerSession: { type: "integer" },
                },
                required: [
                  "week",
                  "theme",
                  "sessionsPerWeek",
                  "minutesPerSession",
                ],
              },
            },
          },
          required: ["title", "weeklyRoadmap"],
        },
      },
    },
  });
}

async function analyze(video) {
  const prompt = [
    `취미: ${video.hobbyName}`,
    `사용자 목표: ${video.goal}`,
    `영상 제목: ${video.title}`,
    `채널: ${video.channelName}`,
    `영상 설명: ${video.description || "설명 없음"}`,
    "",
    "제공된 영상 메타데이터와 썸네일을 바탕으로 사용자가 영상을 보며 따라 할 수 있는 순차적인 한국어 실습 체크리스트를 만드세요.",
    "체크리스트는 3~5단계로 구성하고 각 단계에 구체적인 실습 행동과 예상 소요 시간을 포함하세요.",
    "안전 주의가 필요한 활동이라면 해당 단계 설명에 주의사항을 포함하세요.",
    "사용자의 취미 목표와 영상 주제에 직접 관련된 단계만 만드세요.",
    "영상에서 확인할 수 없는 구체적인 사실은 지어내지 마세요.",
  ].join("\n");
  const content = [{ type: "input_text", text: prompt }];
  if (/^https:\/\/i\.ytimg\.com\//.test(video.thumbnailUrl)) {
    content.push({
      type: "input_image",
      image_url: video.thumbnailUrl,
      detail: "low",
    });
  }
  const body = await requestOpenAi({
    model,
    store: false,
    input: [{ role: "user", content }],
    text: {
      format: {
        type: "json_schema",
        name: "hobby_video_checklist",
        strict: true,
        schema: {
          type: "object",
          additionalProperties: false,
          properties: {
            title: { type: "string" },
            estimatedMinutes: { type: "integer", minimum: 1, maximum: 180 },
            steps: {
              type: "array",
              minItems: 3,
              maxItems: 5,
              items: {
                type: "object",
                additionalProperties: false,
                properties: {
                  title: { type: "string" },
                  description: { type: "string" },
                  estimatedMinutes: { type: "integer", minimum: 1, maximum: 60 },
                },
                required: ["title", "description", "estimatedMinutes"],
              },
            },
          },
          required: ["title", "estimatedMinutes", "steps"],
        },
      },
    },
  });
  const output = body.output
    ?.flatMap((item) => item.content ?? [])
    .find((item) => item.type === "output_text")?.text;
  if (!output) throw new Error("OpenAI 응답에 체크리스트가 없습니다.");
  return JSON.parse(output);
}

async function requestOpenAi(payload) {
  const result = await fetch("https://api.openai.com/v1/responses", {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiKey}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify(payload),
  });
  const body = await result.json();
  if (!result.ok) {
    const error = new Error(body.error?.message ?? "OpenAI API 요청에 실패했습니다.");
    error.statusCode = result.status;
    throw error;
  }
  return body;
}

function validateVideoRequest(body) {
  const required = [
    "videoId",
    "title",
    "thumbnailUrl",
    "channelName",
    "hobbyName",
    "goal",
  ];
  if (!body || required.some((key) => !body[key]?.trim?.())) {
    const error = new Error("영상 분석 요청값을 확인해 주세요.");
    error.statusCode = 400;
    throw error;
  }
}

function validateGuideRequest(body) {
  if (!body || typeof body.input !== "string" || !body.input.trim()) {
    const error = new Error("로드맵 생성 요청값을 확인해 주세요.");
    error.statusCode = 400;
    throw error;
  }
}

async function readJsonBody(request) {
  const chunks = [];
  let size = 0;
  for await (const chunk of request) {
    size += chunk.length;
    if (size > 128 * 1024) {
      const error = new Error("요청 본문이 너무 큽니다.");
      error.statusCode = 413;
      throw error;
    }
    chunks.push(chunk);
  }
  return JSON.parse(Buffer.concat(chunks).toString("utf8"));
}

function sendJson(response, status, body) {
  response.writeHead(status, {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store",
  });
  response.end(JSON.stringify(body));
}

function sendHtml(response, status, body) {
  response.writeHead(status, {
    "Content-Type": "text/html; charset=utf-8",
    "Cache-Control": "public, max-age=300",
    "X-Content-Type-Options": "nosniff",
  });
  response.end(body);
}

const landingPage = `<!doctype html>
<html lang="ko">
  <head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>HobbyMate API</title>
    <style>
      :root {
        color-scheme: light;
        font-family: system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
        background: #fffaf8;
        color: #2d2827;
      }
      * { box-sizing: border-box; }
      body {
        min-height: 100vh;
        margin: 0;
        display: grid;
        place-items: center;
        padding: 24px;
      }
      main {
        width: min(100%, 560px);
        padding: 48px;
        border: 1px solid #f0ded9;
        border-radius: 28px;
        background: white;
        box-shadow: 0 24px 70px rgba(85, 53, 45, 0.1);
      }
      .badge {
        display: inline-flex;
        align-items: center;
        gap: 8px;
        padding: 8px 12px;
        border-radius: 999px;
        background: #fff0ed;
        color: #d84e46;
        font-size: 14px;
        font-weight: 700;
      }
      .dot {
        width: 9px;
        height: 9px;
        border-radius: 50%;
        background: #35a66f;
        box-shadow: 0 0 0 4px #dff5e9;
      }
      h1 {
        margin: 24px 0 12px;
        font-size: clamp(32px, 8vw, 48px);
        letter-spacing: -0.04em;
      }
      p {
        margin: 0;
        color: #746b68;
        font-size: 17px;
        line-height: 1.7;
      }
      a {
        display: inline-block;
        margin-top: 28px;
        padding: 13px 18px;
        border-radius: 14px;
        background: #ff655f;
        color: white;
        font-weight: 700;
        text-decoration: none;
      }
      @media (max-width: 520px) {
        main { padding: 34px 26px; }
      }
    </style>
  </head>
  <body>
    <main>
      <span class="badge"><span class="dot"></span>서비스 정상 운영 중</span>
      <h1>HobbyMate API</h1>
      <p>HobbyMate 앱의 맞춤형 취미 로드맵과 영상 학습 가이드를 제공하는 운영 서버입니다.</p>
      <a href="/health">서버 상태 확인</a>
    </main>
  </body>
</html>`;

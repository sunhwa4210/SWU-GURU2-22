const model = process.env.OPENAI_MODEL ?? "gpt-5.4-mini";

/**
 * [AI 로드맵 생성]
 * 사용자의 학습 조건을 검증하고 주차별 로드맵을 JSON Schema 형식으로 생성한다.
 */
export async function generateGuide(input) {
  if (typeof input !== "string" || !input.trim()) {
    throw httpError(400, "로드맵 생성 요청값을 확인해 주세요.");
  }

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

/**
 * [영상 실습 체크리스트 생성]
 * 영상 정보가 유효한지 검사하고 3~5단계의 실습 체크리스트를 생성한다.
 */
export async function analyzeVideo(video) {
  const required = [
    "videoId",
    "title",
    "thumbnailUrl",
    "channelName",
    "hobbyName",
    "goal",
  ];
  if (!video || required.some((key) => !video[key]?.trim?.())) {
    throw httpError(400, "영상 분석 요청값을 확인해 주세요.");
  }

  const prompt = [
    `취미: ${video.hobbyName}`,
    `사용자 목표: ${video.goal}`,
    `영상 제목: ${video.title}`,
    `채널: ${video.channelName}`,
    `영상 설명: ${video.description || "설명 없음"}`,
    "",
    "제공된 영상 메타데이터와 썸네일을 바탕으로 사용자가 영상을 보며 따라 할 수 있는 실전 체크리스트를 만드세요.",
    "체크리스트는 3~5단계로 구성하고 각 단계에 구체적인 행동과 예상 소요 시간을 포함하세요.",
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
            estimatedMinutes: {
              type: "integer",
              minimum: 1,
              maximum: 180,
            },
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
                  estimatedMinutes: {
                    type: "integer",
                    minimum: 1,
                    maximum: 60,
                  },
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
  if (!output) {
    throw httpError(502, "OpenAI 응답에 체크리스트가 없습니다.");
  }
  return JSON.parse(output);
}

/**
 * [OpenAI API 공통 요청]
 * 서버 환경 변수의 API 키로 요청하고 실패 응답을 상태 코드가 포함된 예외로 변환한다.
 */
async function requestOpenAi(payload) {
  const apiKey = process.env.OPENAI_API_KEY ?? "";
  if (!apiKey) {
    throw httpError(503, "OPENAI_API_KEY 환경 변수를 설정해 주세요.");
  }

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
    throw httpError(
      result.status,
      body.error?.message ?? "OpenAI API 요청에 실패했습니다.",
    );
  }
  return body;
}

/**
 * [공통 오류 응답 생성]
 * 내부 예외를 클라이언트가 공통으로 읽을 수 있는 `{ message }` 응답으로 변환한다.
 */
export function errorResponse(error) {
  return Response.json(
    { message: error?.message ?? "요청을 처리하지 못했습니다." },
    {
      status: error?.statusCode ?? 500,
      headers: { "Cache-Control": "no-store" },
    },
  );
}

/**
 * [HTTP 오류 생성]
 * 일반 Error 객체에 API 응답용 상태 코드를 함께 기록한다.
 */
function httpError(statusCode, message) {
  const error = new Error(message);
  error.statusCode = statusCode;
  return error;
}

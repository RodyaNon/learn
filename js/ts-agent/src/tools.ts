import {BASE_URL, API_KEY, MODEL} from "./config";
const tools = [
    {
        type: "function",
        function: {
            name: "add",
            description: "计算两个数字的和",
            parameters: {
                type: "object",
                properties: {
                    a: {
                        type: "number",
                        description: "第一个数字",
                    },
                    b: {
                        type: "number",
                        description: "第二个数字",
                    },
                },
                required: ["a", "b"],
                additionalProperties: false,
            },
        },
    },
    {
        type: "function",
        function: {
            name: "get_current_time",
            description: "获取当前日期和时间",
            parameters: {
                type: "object",
                properties: {},
                additionalProperties: false,
            },
        },
    },
];

export function runTool(name: string, argumentsJson: string): string {
    const args: unknown = JSON.parse(argumentsJson || "{}");

    switch (name) {
        case "add": {
            if (
                typeof args !== "object" ||
                args === null ||
                !("a" in args) ||
                !("b" in args) ||
                typeof args.a !== "number" ||
                typeof args.b !== "number"
            ) {
                throw new Error("add 工具需要两个数字参数 a 和 b");
            }

            return JSON.stringify({
                result: args.a + args.b,
            });
        }

        case "get_current_time":
            return JSON.stringify({
                dateTime: new Date().toLocaleString("zh-CN", {
                    timeZone: "Asia/Shanghai",
                }),
                timeZone: "Asia/Shanghai",
            });

        default:
            throw new Error(`未知工具：${name}`);
    }
}

export async function callModel(messages: Message[]): Promise<Message> {
    const response = await fetch(`${BASE_URL}/chat/completions`, {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${API_KEY}`,
        },
        body: JSON.stringify({
            model: MODEL,
            messages,
            tools,
            tool_choice: "auto",
            temperature: 0,
        }),
    });
    console.log({
        model: MODEL,
        messages,
        tools,
        tool_choice: "auto",
        temperature: 0,
    });
    const data = (await response.json()) as ChatResponse;

    if (!response.ok) {
        throw new Error(
            `模型请求失败（HTTP ${response.status}）：${
                data.error?.message ?? "未知错误"
            }`,
        );
    }

    const message = data.choices?.[0]?.message;

    if (!message) {
        throw new Error("模型没有返回有效消息");
    }

    return message;
}
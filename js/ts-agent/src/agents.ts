import {callModel, runTool} from "./tools";

export async function runAgent(question: string): Promise<string> {
    const messages: Message[] = [
        {
            role: "system",
            content:
                "你是一个小型学习 Agent。需要计算或查询时间时，必须调用工具。" +
                "拿到工具结果后，再用简洁的中文回答用户。",
        },
        {
            role: "user",
            content: question,
        },
    ];

    // 限制循环次数，避免模型反复调用工具。
    for (let step = 1; step <= 6; step++) {
        const assistantMessage = await callModel(messages);
        console.log(assistantMessage);
        messages.push(assistantMessage);

        // 没有工具调用，说明模型已经准备给出最终答案。
        if (!assistantMessage.tool_calls?.length) {
            return assistantMessage.content ?? "模型没有返回文字内容";
        }

        // 模型只负责“决定调用什么”，真正执行工具的是我们的程序。
        for (const toolCall of assistantMessage.tool_calls) {
            const { name, arguments: argumentsJson } = toolCall.function;

            console.log(`\n[工具调用] ${name}(${argumentsJson})`);

            let toolResult: string;

            try {
                toolResult = runTool(name, argumentsJson);
            } catch (error) {
                toolResult = JSON.stringify({
                    error: error instanceof Error ? error.message : String(error),
                });
            }

            console.log(`[工具结果] ${toolResult}`);

            // 工具结果必须通过 tool 消息交还给模型。
            messages.push({
                role: "tool",
                tool_call_id: toolCall.id,
                content: toolResult,
            });
        }
    }

    throw new Error("Agent 已达到最大循环次数");
}
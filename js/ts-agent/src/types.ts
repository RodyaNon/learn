interface ToolCall {
    id: string;
    type: "function";
    function: {
        name: string;
        arguments: string;
    };
}

interface Message {
    role: "system" | "user" | "assistant" | "tool";
    content: string | null;
    tool_calls?: ToolCall[];
    tool_call_id?: string;
}

interface ChatResponse {
    choices?: Array<{
        message: Message;
    }>;
    error?: {
        message: string;
    }
}
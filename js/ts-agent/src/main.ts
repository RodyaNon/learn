import * as readline from "node:readline";
import {runAgent}  from "./agents";

async function main() {
    const rl = readline.createInterface({
        input: process.stdin,
        output: process.stdout,
    });

    const question = "1000 + 2 等于多少？"

    try {
        const answer = await runAgent(question);
        console.log(`\nAgent：${answer}\n`);
    } catch (error) {
        console.error(
            `\n出错了：${error instanceof Error ? error.message : String(error)}\n`,
        );
    }
}

main().catch((error: unknown) => {
    console.error(error);
    process.exitCode = 1;
});
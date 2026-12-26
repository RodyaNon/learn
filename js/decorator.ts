// ts 可以自动推断返回值类型，可以不写
// 第一个参数，被装饰本身。
// 第二个参数，装饰器的上下文信息，_表示没有用到。
function logClass(constructor: any, _context: ClassDecoratorContext) {
    console.log("【类日志】");
}

// 有参方法装饰器
// 闭包方法拿到入参即可，再包一层函数
// 第一层发生在类定义阶段，返回第二层函数
function log(tag: string) {
    // 返回真正的装饰器方法
    return function (original: any, context: ClassMethodDecoratorContext) {
        // 返回替代原方法的新方法
        // this == 调用这个方法的对象
        // args == 调用这个方法的入参
        return function (this: any, ...args: any[]) {
            console.log(`${tag} 调用 ${String(context.name)}，参数：`, args);
            return original.apply(this, args);
        };

    };
}

@logClass
class Calculator {

    @log("【方法日志】")
    add(a: number, b: number): number {
        return a + b;
    }
}

const calc = new Calculator();
calc.add(1, 2);

// 也可以混合使用
function enhance(tag: string) {
    return function (value: any, context: any): any {
        // 判断方法还是类
        if (context.kind === "class") {
            console.log(`${tag} 正在装饰类：${String(context.name)}`);

            // 不返回新类，保留原类
            return;
        }

        if (context.kind === "method") {
            const original = value;

            return function (this: any, ...args: any[]) {
                console.log(
                    `${tag} 调用方法 ${String(context.name)}，参数：`,
                    args
                );

                return original.apply(this, args);
            };
        }
    };
}

@enhance("【演示】")
class Calculator1 {
    @enhance("【演示】")
    add(a: number, b: number): number {
        return a + b;
    }
}

new Calculator1().add(1, 2);


// 更灵活的，Object.getOwnPropertyNames(prototype) 可以拿到方法和类构造器
function logAllMethods(
    constructor: any,
    context: ClassDecoratorContext
) {
    const prototype = constructor.prototype;

    for (const name of Object.getOwnPropertyNames(prototype)) {
        if (name === "constructor") continue;

        const descriptor = Object.getOwnPropertyDescriptor(
            prototype,
            name
        )!;

        if (typeof descriptor.value !== "function") continue;

        const original = descriptor.value;

        descriptor.value = function (this: any, ...args: any[]) {
            console.log(`调用 ${name}，参数：`, args);
            return original.apply(this, args);
        };

        Object.defineProperty(prototype, name, descriptor);
    }
}

@logAllMethods
class Calculator2 {
    add(a: number, b: number): number {
        return a + b;
    }

    multiply(a: number, b: number): number {
        return a * b;
    }
}

const calc1 = new Calculator2();
calc1.add(1, 2);
calc1.multiply(3, 4);
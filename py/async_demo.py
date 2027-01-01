import asyncio
import time

def small():
    yield 1
    yield 2

# yield from 中间托付给其他函数
def big():
    yield "next"
    yield from small()
    yield "last"
b = big()

print(next(b))
print(list(b))
print()

###################################
# async 标记这个函数中间会等",await 标记在那等
async def task(name, sec):
    print(name, '开始')
    # 这里不占用线程资源
    await asyncio.sleep(sec)
    print(name, '完成')

async def main():
    t0 = time.monotonic()
    await asyncio.gather(task('洗衣服', 1), task('烧水', 1))
    print(f'耗时 {time.monotonic()-t0:.2f}s')
    print()
asyncio.run(main())

######################################
# async for 一个一个收，每次收之前可能要等
async def countdown():           # 注意：async def 里面出现了 yield！
    for i in [3, 2, 1]:
        await asyncio.sleep(1)
        yield i

async def main1():
    t0 = time.monotonic()
    async for n in countdown():
        print(n)
        print(f'耗时 {time.monotonic()-t0:.2f}s')
asyncio.run(main1())
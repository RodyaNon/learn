import asyncio
import time

t0 = time.monotonic()
def log(msg):
    print(f'[{time.monotonic()-t0:.1f}s] {msg}')

async def boil_water():
    log('坐上水壶')
    await asyncio.sleep(1)
    log('水开了')
    return '开水'

async def make_tea():
    log('找茶叶')
    await asyncio.sleep(0.5)
    water = await boil_water()
    log(f'用{water}泡茶')
    await asyncio.sleep(0.5)
    log('茶好了')
    return '茶'

async def wash():
    log('衣服下锅')
    await asyncio.sleep(2)
    log('衣服洗好')

async def main():
    await asyncio.gather(make_tea(), wash())

asyncio.run(main())
print()


# 本质状态机，还是比较简单的，即时的return，栈帧一般不会溢出，深调用才会，return本质栈被退出
# 状态机被保存变成了堆上的对象。
# ”无栈“协程这个概念，这个无栈是指其不像jvm一样额外划定了一份内部虚拟栈维护程序调研关系，
# 其用的方法其实是将原本的方法构建成状态机，能让系统调用，可以抽象的看成，一个系统栈，给一个状态机干活，
# return后就是栈并没有像和其他方法一样是压着的，等下一次再调用这个状态机继续即可

DONE = None

class BoilWater:
    def __init__(self):
        self.state = 0
        self.result = None

    def step(self, now):
        match self.state:
            case 0:
                log2(now, '坐上水壶')
                self.state = 1
                return now + 1
            case 1:
                log2(now, '水开了')
                self.result = '开水'
                self.state = 2
                return DONE

class MakeTea:
    def __init__(self):
        self.state = 0
        self.sub = None
        self.water = None
        self.result = None

    def step(self, now):
        match self.state:
            case 0:
                log2(now, '找茶叶')
                self.state = 1
                return now + 0.5
            case 1:
                self.sub = BoilWater()
                self.state = 2
                return now
            case 2:
                wake = self.sub.step(now)
                if wake is not DONE:
                    return wake
                self.water = self.sub.result
                self.sub = None
                self.state = 3
                return now
            case 3:
                log2(now, f'用{self.water}泡茶')
                self.state = 4
                return now + 0.5
            case 4:
                log2(now, '茶好了')
                self.result = '茶'
                self.state = 5
                return DONE

class Wash:
    def __init__(self):
        self.state = 0

    def step(self, now):
        match self.state:
            case 0:
                log2(now, '衣服下锅')
                self.state = 1
                return now + 2
            case 1:
                log2(now, '衣服洗好')
                self.state = 2
                return DONE

def log2(now, msg):
    print(f'[{now:.1f}s] {msg}')

def run(*tasks):
    ready = [(t, 0.0) for t in tasks]
    now = 0.0
    while ready:
        i = min(range(len(ready)), key=lambda i: ready[i][1])
        t, wake = ready.pop(i)
        now = max(now, wake) # 这里是应当是真阻塞
        nxt = t.step(now)
        if nxt is not DONE:
            ready.append((t, nxt))

run(MakeTea(), Wash())

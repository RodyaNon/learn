package main

import (
	"context"
	"fmt"
	"sync"
	"time"
)

type Job struct {
	ID   int
	Data int
}

type Result struct {
	JobID  int
	Output int
	Worker int
}

var start = time.Now()

// jobs <-chan Job 表示只读不发，chan<-是只写
// 新增 ctx 参数：工人干活期间随时听候"取消/超时"广播
func worker(ctx context.Context, id int, jobs <-chan Job, results chan<- Result, wg *sync.WaitGroup) {
	defer wg.Done()
	for {

		var j Job
		// 领任务或退出任务
		select {
		case <-ctx.Done(): // 取消广播到达 → 立刻下班
			logf("worker %d 在领活时收到取消：%v\n", id, ctx.Err())
			return
		case job, ok := <-jobs:
			if !ok { // jobs 已关闭且取空 → 正常下班
				return
			}
			j = job
		}

		delay := 100 * time.Millisecond // 模拟耗时操作
		if j.Data%2 == 1 {
			delay *= 10
		}

		logf("worker %d 开始 job %d\n", id, j.ID)
		// 阻塞等待，哪个先就那个执行，这样睡觉可以中断
		select {
		case <-ctx.Done():
			logf("worker %d 的 job %d 干到一半被取消！\n", id, j.ID)
			return
		case <-time.After(delay):
		}

		results <- Result{JobID: j.ID, Output: j.Data * j.Data, Worker: id}
	}
}

func main() {
	const numJobs, numWorkers = 20, 3

	// 总预算 2 秒：到点自动向所有拿着这个 ctx 的协程广播取消。
	// 想手动控制就换成 context.WithCancel(...)，自己挑时机调 cancel()
	ctx, cancel := context.WithTimeout(context.Background(), 2*time.Second)
	defer cancel() // 铁律：拿到 cancel 必须 defer，即使超时已触发也要调，释放内部资源

	// 第二个参数是容量，代表缓冲容量；无参则无缓冲：容量 0
	jobs := make(chan Job, numJobs)
	results := make(chan Result, numJobs)

	var wg sync.WaitGroup
	// 为什么要worker限流？不采用per-job？
	// 限流，以防下游被打崩。
	for w := 1; w <= numWorkers; w++ {
		wg.Add(1)
		go worker(ctx, w, jobs, results, &wg)
	}

	// 任务
	for j := 1; j <= numJobs; j++ {
		jobs <- Job{ID: j, Data: j}
	}
	// 宣布无任务，广播
	close(jobs)

	// 让收尾协程等，main 不等
	go func() {
		wg.Wait()
		close(results)
	}()

	total, done := 0, 0
	for r := range results {
		logf("job %d -> %d (由 worker %d 完成)\n", r.JobID, r.Output, r.Worker)
		total += r.Output
		done++
	}

	// ctx.Err() 告诉你收场原因：nil=正常干完，DeadlineExceeded=超时，Canceled=手动取消
	if ctx.Err() != nil {
		logf("超时收场（%v）：完成 %d/%d，合计 %d\n", ctx.Err(), done, numJobs, total)
	} else {
		logf("全部完成 %d/%d，合计 %d\n", done, numJobs, total)
	}
}

func logf(format string, args ...any) {
	fmt.Printf("[%5.2fs] %s", time.Since(start).Seconds(), fmt.Sprintf(format, args...))
}

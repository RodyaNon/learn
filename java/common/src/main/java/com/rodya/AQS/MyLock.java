package com.rodya.AQS;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;

// 可重入，把 AtomicBoolean 改成 AtomicInteger 并维护下递增递减逻辑
// 非公平锁，取决于刚进来的时候是先尝试抢锁，还是直接进队列
// 悲观锁，真的有把锁，要考虑锁资源竞争与处理。 而乐观锁核心为 peek and cas
public class MyLock {

    AtomicInteger state = new AtomicInteger(0);

    Thread owner = null;

    // 这个链表修改的原子性。
    AtomicReference<Node> head = new AtomicReference<>(new Node());
    AtomicReference<Node> tail = new AtomicReference<>(head.get());

    void lock() {
        // 进来就尝试抢，非公平
        if (state.get() == 0) {
            if (state.compareAndSet(0,1)) {
                System.out.println(Thread.currentThread().getName() + "拿到锁！");
                owner = Thread.currentThread();
                return;
            }
        } else {
            // 可重入的。
           if (owner == Thread.currentThread()) {
               System.out.println(Thread.currentThread().getName() + "哥们又拿到了！次数为：" + state.incrementAndGet());
               return;
           }
        }
        // 没抢到,加入链表尾部
        Node current = new Node();
        current.thread = Thread.currentThread();
        while (true) {
            Node currentTail = tail.get();
            if (tail.compareAndSet(currentTail,current)) {
                System.out.println(Thread.currentThread().getName() + "加入链表尾部。");
                current.pre = currentTail;
                currentTail.next = current;
                break;
            }
        }
        // 开始进入抢占逻辑，但是 不是 非公平那种进来就抢，而是朴素的看队头是不是自己
        while (true) {
            if (current.pre == head.get() && state.compareAndSet(0, 1)) {
                owner = Thread.currentThread();
                head.set(current);
                current.pre.next = null;
                current.pre = null;
                System.out.println(Thread.currentThread().getName() + "被唤醒之后，拿到锁");
                return;
            }
            LockSupport.park();
        }
    }

    void unlock() {
        if(this.owner != Thread.currentThread()) {
            throw new IllegalStateException("当前线程并没有锁，不能解锁");
        }
        int i = state.get();
        if (i > 1){
            state.set(i-1);
            System.out.println(Thread.currentThread().getName() + "解锁，归还可重入数" + (i-1));
            return;
        }
        if (i <= 0){
            throw new IllegalStateException("重入锁解锁错误！");
        }
        Node headTail = head.get();
        Node next = headTail.next;
        owner = null;
        state.set(0);
        if (next != null) {
            System.out.println(Thread.currentThread().getName() + "唤醒了" + next.thread.getName());
            // 定向唤醒下一个
            LockSupport.unpark(next.thread);
        }
    }

    class Node {
        Node pre;
        Node next;
        Thread thread;
    }
}

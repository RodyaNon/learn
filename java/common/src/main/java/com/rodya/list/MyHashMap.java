package com.rodya.list;

import javax.swing.text.StyledEditorKit;
import java.util.HashMap;

public class MyHashMap<K,V> {

    private Node<K,V>[] table = new Node[16];
    private int size = 0;

    public V put(K key, V value) {
        // hash后插入
        int keyIndex = hash(key);
        Node<K,V> head = table[keyIndex];
        // 头插法
        if (head == null) {
            table[keyIndex] = new Node<>(key, value);
            size++;
            // 扩容
            resize();
            return null;
        }
        // 沿着链表查查
        while (true) {
            if (head.key.equals(key)) {
                V oldValue = head.value;
                head.value = value;
                return oldValue;
            }
            if (head.next == null) {
                head.next = new Node<>(key, value);
                size++;
                resize();
                return null;
            }
            head = head.next;
        }
    }

    public V get(K key) {
        int keyIndex = hash(key);
        Node<K,V> head = table[keyIndex];
        while (head != null) {
            if (head.key.equals(key)) {
                return head.value;
            }
            head = head.next;
        }
        return null;
    }

    public V remove(K key) {
        int keyIndex = hash(key);
        Node<K,V> head = table[keyIndex];
        // 为空
        if (head == null) {
            return null;
        }
        // 第一个就是
        if (head.key.equals(key)) {
            table[keyIndex] = head.next;
            size--;
            return head.value;
        }
        // 往链表里找
        Node<K,V> pre = head;
        Node<K,V> current = head.next;
        while (current != null) {
            if (current.key.equals(key)) {
                pre.next = current.next;
                size--;
                return current.value;
            }
            pre = pre.next;
            current = current.next;
        }
        return null;
    }

    private void resize() {
        if (this.size < table.length * 0.75) {
            return;
        }

        Node<K,V>[] newTable = new Node[this.table.length * 2];
        Node<K,V>[] tailTable = new Node[this.table.length * 2];

        for (Node<K,V> head : this.table) {
            Node<K,V> current = head;

            while (current != null) {
                // 保存下一个旧链表节点
                Node<K,V> next = current.next;
                int newIndex = current.key.hashCode() & (newTable.length - 1);
                // 切断旧链表
                current.next = null;

                if (newTable[newIndex] == null) {
                    // 新链表第一个节点
                    newTable[newIndex] = current;
                } else {
                    // 已有尾节点，放到后面
                    tailTable[newIndex].next = current;
                }
                // 记录尾指针。恢复
                tailTable[newIndex] = current;
                current = next;
            }
        }
        this.table = newTable;
    }

    public int size() {
        return size;
    }

    public int hash(Object key) {
        return key.hashCode() & (table.length - 1);
    }

    class Node<K,V> {
        K key;
        V value;
        Node<K,V> pre;
        Node<K,V> next;

        public Node(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }
}

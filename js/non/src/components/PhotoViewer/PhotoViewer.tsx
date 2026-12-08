import { useState } from "react";
import { createPortal } from "react-dom";
import styles from "./PhotoViewer.module.css";

export type Photo = {
    id: number;
    src: string;
    alt: string;
    width: number;
    height: number;
    isFavorite: boolean;
    note: string;
};

type PhotoViewerProps = {
    photo: Photo | null;
    isFavorite: boolean;
    note: string;
    canRefresh: boolean;
    onRefreshRandom: () => void;
    onToggleFavorite: () => void;
    onNoteChange: (value: string) => void;
    onDelete: () => void;
};

export function PhotoViewer({
    photo,
    isFavorite,
    note,
    canRefresh,
    onRefreshRandom,
    onToggleFavorite,
    onNoteChange,
    onDelete,
}: PhotoViewerProps) {
    const [notesOpen, setNotesOpen] = useState(false);
    const [confirmOpen, setConfirmOpen] = useState(false);

    return (
        <aside className={styles.viewer}>
            <div className={styles.stage}>
                {photo ? (
                    <img
                        className={styles.image}
                        src={photo.src}
                        alt={photo.alt}
                        width={photo.width}
                        height={photo.height}
                    />
                ) : (
                    <p className={styles.placeholder}>
                        {canRefresh
                            ? "点击右侧照片查看大图"
                            : "还没有收藏的照片，先收藏几张吧"}
                    </p>
                )}
            </div>

            {photo && (
                <>
                    <div className={styles.actions}>
                        <button
                            type="button"
                            className={`${styles.actionButton} ${
                                isFavorite ? styles.favoriteActive : ""
                            }`}
                            onClick={onToggleFavorite}
                            aria-pressed={isFavorite}
                            aria-label={isFavorite ? "取消收藏" : "收藏"}
                            title={isFavorite ? "取消收藏" : "收藏"}
                        >
                            <svg
                                viewBox="0 0 24 24"
                                fill={isFavorite ? "currentColor" : "none"}
                                stroke="currentColor"
                                strokeWidth="1.8"
                                strokeLinecap="round"
                                strokeLinejoin="round"
                            >
                                <path d="M20.8 8.6a5 5 0 0 0-8.8-3.1A5 5 0 0 0 3.2 8.6c0 5.2 8.8 10.4 8.8 10.4s8.8-5.2 8.8-10.4Z" />
                            </svg>
                        </button>

                        <button
                            type="button"
                            className={styles.actionButton}
                            onClick={() => setNotesOpen((open) => !open)}
                            aria-expanded={notesOpen}
                            aria-label="笔记"
                            title="笔记"
                        >
                            <svg
                                viewBox="0 0 24 24"
                                fill="none"
                                stroke="currentColor"
                                strokeWidth="1.8"
                                strokeLinecap="round"
                                strokeLinejoin="round"
                            >
                                <path d="M4 5h16v11l-4 4H4z" />
                                <path d="M16 20v-4h4" />
                                <path d="M8 9h8" />
                                <path d="M8 13h5" />
                            </svg>
                        </button>

                        <button
                            type="button"
                            className={`${styles.actionButton} ${styles.deleteButton}`}
                            onClick={() => setConfirmOpen(true)}
                            aria-label="删除照片"
                            title="删除照片"
                        >
                            <svg
                                viewBox="0 0 24 24"
                                fill="none"
                                stroke="currentColor"
                                strokeWidth="1.8"
                                strokeLinecap="round"
                                strokeLinejoin="round"
                            >
                                <path d="M4 7h16" />
                                <path d="M9 7V4h6v3" />
                                <path d="M6 7l1 13h10l1-13" />
                                <path d="M10 11v6M14 11v6" />
                            </svg>
                        </button>

                        <button
                            type="button"
                            className={`${styles.actionButton} ${styles.refreshButton}`}
                            onClick={onRefreshRandom}
                            disabled={!canRefresh}
                            aria-label="随机换一张收藏"
                            title="随机换一张收藏"
                        >
                            <svg
                                viewBox="0 0 24 24"
                                fill="none"
                                stroke="currentColor"
                                strokeWidth="1.8"
                                strokeLinecap="round"
                                strokeLinejoin="round"
                            >
                                <path d="M20 12a8 8 0 1 1-2.3-5.7" />
                                <path d="M20 4v5h-5" />
                            </svg>
                        </button>
                    </div>

                    {notesOpen && (
                        <div className={styles.notePanel}>
                            <textarea
                                className={styles.note}
                                value={note}
                                placeholder="记录这张照片的内容、想法或拍摄信息……"
                                onChange={(event) => onNoteChange(event.target.value)}
                            />
                        </div>
                    )}
                </>
            )}

            {confirmOpen && photo &&
                createPortal(
                    <div
                        className={styles.backdrop}
                        role="presentation"
                        onClick={() => setConfirmOpen(false)}
                    >
                        <div
                            className={styles.dialog}
                            role="dialog"
                            aria-modal="true"
                            aria-labelledby="delete-dialog-title"
                            onClick={(event) => event.stopPropagation()}
                        >
                            <p className={styles.dialogTitle} id="delete-dialog-title">
                                删除这张照片？
                            </p>
                            <p className={styles.dialogText}>
                                删除后这条记录会从图库中移除，磁盘上的原图不受影响。
                            </p>
                            <div className={styles.dialogActions}>
                                <button
                                    type="button"
                                    className={styles.ghostButton}
                                    onClick={() => setConfirmOpen(false)}
                                >
                                    取消
                                </button>
                                <button
                                    type="button"
                                    className={styles.dangerButton}
                                    onClick={() => {
                                        setConfirmOpen(false);
                                        onDelete();
                                    }}
                                >
                                    删除
                                </button>
                            </div>
                        </div>
                    </div>,
                    document.body,
                )}
        </aside>
    );
}

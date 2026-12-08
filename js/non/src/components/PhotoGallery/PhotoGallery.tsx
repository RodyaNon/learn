import { useEffect, useRef, useState } from "react";
import {
    deletePhoto,
    setPhotoFavorite,
    setPhotoNote,
    type Photo,
} from "../../api/photos";
import { PhotoViewer } from "../PhotoViewer/PhotoViewer";
import styles from "./PhotoGallery.module.css";

type PhotoGalleryProps = {
    photos: Photo[];
};

function pickRandom(photos: Photo[], excludeId: number | null): Photo | null {
    if (photos.length === 0) return null;

    const pool =
        photos.length > 1 ? photos.filter((photo) => photo.id !== excludeId) : photos;

    return pool[Math.floor(Math.random() * pool.length)];
}

export function PhotoGallery({ photos }: PhotoGalleryProps) {
    const [currentId, setCurrentId] = useState<number | null>(null);
    const [removedIds, setRemovedIds] = useState<Set<number>>(new Set());
    // 本地覆盖值：优先于接口返回的数据，避免等待期间界面闪回
    const [favoriteOverrides, setFavoriteOverrides] = useState<Record<number, boolean>>({});
    const [noteOverrides, setNoteOverrides] = useState<Record<number, string>>({});
    const noteTimer = useRef<number | null>(null);

    const visiblePhotos = photos.filter((photo) => !removedIds.has(photo.id));

    const favorites = visiblePhotos.filter(
        (photo) => favoriteOverrides[photo.id] ?? photo.isFavorite,
    );

    // 首次拿到数据时，随机挑一张收藏照片放到左侧
    useEffect(() => {
        if (currentId !== null || visiblePhotos.length === 0) return;

        const first = pickRandom(
            visiblePhotos.filter((photo) => photo.isFavorite),
            null,
        );

        if (first) {
            setCurrentId(first.id);
        }
    }, [visiblePhotos, currentId]);

    useEffect(() => {
        return () => {
            if (noteTimer.current !== null) {
                window.clearTimeout(noteTimer.current);
            }
        };
    }, []);

    const currentPhoto = visiblePhotos.find((photo) => photo.id === currentId) ?? null;

    const isFavorite = currentPhoto
        ? favoriteOverrides[currentPhoto.id] ?? currentPhoto.isFavorite
        : false;

    const refreshRandom = () => {
        const next = pickRandom(favorites, currentId);

        if (next) {
            setCurrentId(next.id);
        }
    };

    const handleDelete = async () => {
        if (!currentPhoto) return;

        const id = currentPhoto.id;

        try {
            await deletePhoto(id);
        } catch {
            return;
        }

        setRemovedIds((previous) => new Set(previous).add(id));

        const next = pickRandom(
            favorites.filter((photo) => photo.id !== id),
            id,
        );

        setCurrentId(next ? next.id : null);
    };

    const toggleFavorite = async () => {
        if (!currentPhoto) return;

        const id = currentPhoto.id;
        const next = !isFavorite;

        setFavoriteOverrides((previous) => ({ ...previous, [id]: next }));

        try {
            await setPhotoFavorite(id, next);
        } catch {
            setFavoriteOverrides((previous) => ({ ...previous, [id]: !next }));
        }
    };

    const changeNote = (value: string) => {
        if (!currentPhoto) return;

        const id = currentPhoto.id;

        setNoteOverrides((previous) => ({ ...previous, [id]: value }));

        if (noteTimer.current !== null) {
            window.clearTimeout(noteTimer.current);
        }

        noteTimer.current = window.setTimeout(() => {
            setPhotoNote(id, value).catch(() => {});
        }, 500);
    };

    const rows = [0, 1, 2].map((rowIndex) =>
        visiblePhotos.filter((_, index) => index % 3 === rowIndex),
    );

    return (
        <div className={styles.layout}>
            <PhotoViewer
                photo={currentPhoto}
                isFavorite={isFavorite}
                note={
                    currentPhoto
                        ? noteOverrides[currentPhoto.id] ?? currentPhoto.note ?? ""
                        : ""
                }
                canRefresh={favorites.length > 0}
                onRefreshRandom={refreshRandom}
                onToggleFavorite={toggleFavorite}
                onNoteChange={changeNote}
                onDelete={handleDelete}
            />

            <section className={styles.section} id="gallery">
                <div className={styles.rows}>
                    {rows.map((rowPhotos, rowIndex) => (
                        <div className={styles.viewport} key={rowIndex}>
                            <div className={styles.track}>
                                {[...rowPhotos, ...rowPhotos].map((photo, index) => (
                                    <button
                                        type="button"
                                        className={styles.item}
                                        key={`${rowIndex}-${photo.id}-${index}`}
                                        style={{
                                            aspectRatio: photo.width / photo.height,
                                        }}
                                        onClick={() => setCurrentId(photo.id)}
                                        aria-label={`查看大图：${photo.alt}`}
                                        aria-hidden={index >= rowPhotos.length}
                                        tabIndex={index >= rowPhotos.length ? -1 : 0}
                                    >
                                        <img
                                            className={styles.image}
                                            src={photo.src}
                                            alt={photo.alt}
                                            width={photo.width}
                                            height={photo.height}
                                            loading="lazy"
                                        />
                                    </button>
                                ))}
                            </div>
                        </div>
                    ))}
                </div>
            </section>
        </div>
    );
}

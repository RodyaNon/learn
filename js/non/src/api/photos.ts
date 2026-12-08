export type Photo = {
    id: number;
    src: string;
    alt: string;
    width: number;
    height: number;
    isFavorite: boolean;
    note: string;
};

export async function getPhotos(): Promise<Photo[]> {
    const response = await fetch("/api/photos");

    if (!response.ok) {
        throw new Error(`照片加载失败：${response.status}`);
    }

    return response.json();
}

export async function setPhotoFavorite(
    id: number,
    isFavorite: boolean,
): Promise<{ id: number; isFavorite: boolean }> {
    const response = await fetch(`/api/photos/${id}/favorite`, {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ isFavorite }),
    });

    if (!response.ok) {
        throw new Error(`收藏失败：${response.status}`);
    }

    return response.json();
}

export async function deletePhoto(id: number): Promise<{ id: number }> {
    const response = await fetch(`/api/photos/${id}`, { method: "DELETE" });

    if (!response.ok) {
        throw new Error(`删除失败：${response.status}`);
    }

    return response.json();
}

export async function setPhotoNote(
    id: number,
    note: string,
): Promise<{ id: number; note: string }> {
    const response = await fetch(`/api/photos/${id}/note`, {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ note }),
    });

    if (!response.ok) {
        throw new Error(`笔记保存失败：${response.status}`);
    }

    return response.json();
}

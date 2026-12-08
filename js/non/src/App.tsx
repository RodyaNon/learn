import './App.css';
import { useEffect, useState } from "react";
import { getPhotos, type Photo } from "./api/photos";
import { PhotoGallery } from "./components/PhotoGallery/PhotoGallery.tsx";

function App() {

    const [photos, setPhotos] = useState<Photo[]>([]);
    const [error, setError] = useState("");

    useEffect(() => {
        getPhotos()
            .then(setPhotos)
            .catch((err: unknown) => {
                setError(err instanceof Error ? err.message : "加载失败");
            });
    }, []);

    return (
        <main>
            {error && <p>{error}</p>}
            <PhotoGallery photos={photos} />
        </main>
    );
}

export default App

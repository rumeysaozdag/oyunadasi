import { useEffect } from 'react';
import { BrowserRouter, Navigate, Route, Routes, useParams } from 'react-router-dom';
import { Layout } from './components/Layout';
import { GamesPage } from './pages/GamesPage';
import { HomePage } from './pages/HomePage';
import { LeaderboardPage } from './pages/LeaderboardPage';
import { ProfilePage } from './pages/ProfilePage';
import { RoomPage } from './pages/RoomPage';
import { useAppStore } from './store/useAppStore';

function InviteRedirect() {
  const { code } = useParams();
  return <Navigate to={`/oda?code=${encodeURIComponent(code ?? '')}`} replace />;
}

export function App() {
  const bootstrap = useAppStore((s) => s.bootstrap);

  useEffect(() => {
    void bootstrap();
  }, [bootstrap]);

  return (
    <BrowserRouter>
      <Routes>
        <Route element={<Layout />}>
          <Route index element={<HomePage />} />
          <Route path="/oyunlar" element={<GamesPage />} />
          <Route path="/oda" element={<RoomPage />} />
          <Route path="/join/:code" element={<InviteRedirect />} />
          <Route path="/liderlik" element={<LeaderboardPage />} />
          <Route path="/profil" element={<ProfilePage />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}

export default App;

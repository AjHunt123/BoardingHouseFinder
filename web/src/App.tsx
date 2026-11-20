import { BrowserRouter } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { AppRoutes } from './routes/AppRoutes';
import { isFirebaseConfigured } from './services/firebase';

/** Shown instead of a blank page when web/.env.local has not been created yet. */
function SetupNotice() {
  return (
    <div className="auth-page">
      <div className="auth-card">
        <h1>Almost ready</h1>
        <p>The web app needs your Firebase settings.</p>
        <ol>
          <li>
            In the <code>web</code> folder, copy <code>.env.example</code> to <code>.env.local</code>.
          </li>
          <li>
            Put your Firebase <strong>apiKey</strong> after <code>VITE_FIREBASE_API_KEY=</code>.
          </li>
          <li>Stop the dev server (Ctrl+C) and run <code>npm run dev</code> again.</li>
        </ol>
      </div>
    </div>
  );
}

export default function App() {
  if (!isFirebaseConfigured()) return <SetupNotice />;
  return (
    <AuthProvider>
      <BrowserRouter>
        <AppRoutes />
      </BrowserRouter>
    </AuthProvider>
  );
}

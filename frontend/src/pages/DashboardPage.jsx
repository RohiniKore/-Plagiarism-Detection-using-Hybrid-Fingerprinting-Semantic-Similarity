import { useEffect, useState } from "react";
import { Link, useOutletContext } from "react-router-dom";
import { getDocuments, getComparisonHistory } from "../api.js";

export default function DashboardPage() {
  const { user } = useOutletContext();
  const [documents, setDocuments] = useState(null);
  const [comparisons, setComparisons] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    Promise.all([getDocuments(), getComparisonHistory()])
      .then(([docs, comps]) => {
        setDocuments(docs);
        setComparisons(comps);
      })
      .catch((e) => setError(e.message));
  }, []);

  const loading = documents === null || comparisons === null;
  const avgHybrid = comparisons?.length
    ? comparisons.reduce((sum, c) => sum + c.hybridScore, 0) / comparisons.length
    : 0;

  const documentNameById = new Map((documents ?? []).map((d) => [d.id, d.fileName]));

  return (
    <div className="page-container">
      <div className="dashboard-welcome">
        <h2>Welcome back, {user.displayName}</h2>
        <Link to="/compare" className="cta-button">
          + New Comparison
        </Link>
      </div>

      {error && <p className="error">{error}</p>}

      {!loading && (
        <>
          <div className="stat-grid">
            <div className="stat-card">
              <span className="stat-value">{documents.length}</span>
              <span className="stat-label">Documents uploaded</span>
            </div>
            <div className="stat-card">
              <span className="stat-value">{comparisons.length}</span>
              <span className="stat-label">Comparisons run</span>
            </div>
            <div className="stat-card">
              <span className="stat-value">{Math.round(avgHybrid * 100)}%</span>
              <span className="stat-label">Average hybrid score</span>
            </div>
          </div>

          <div className="dashboard-columns">
            <div className="dashboard-column">
              <h3>Recent documents</h3>
              {documents.length === 0 && <p className="empty-state">No documents uploaded yet.</p>}
              <ul className="dashboard-list">
                {documents.slice(0, 8).map((doc) => (
                  <li key={doc.id} className="dashboard-list-row">
                    <span>{doc.fileName}</span>
                    <span className="empty-state">{new Date(doc.uploadedAt).toLocaleDateString()}</span>
                  </li>
                ))}
              </ul>
            </div>

            <div className="dashboard-column">
              <h3>Recent comparisons</h3>
              {comparisons.length === 0 && <p className="empty-state">No comparisons run yet.</p>}
              <ul className="dashboard-list">
                {comparisons.slice(0, 8).map((c) => (
                  <li key={c.id} className="dashboard-list-row">
                    <span>
                      {documentNameById.get(c.sourceDocumentId) ?? `#${c.sourceDocumentId}`} vs{" "}
                      {documentNameById.get(c.targetDocumentId) ?? `#${c.targetDocumentId}`}
                    </span>
                    <span className="pill pill-verbatim">{Math.round(c.hybridScore * 100)}%</span>
                  </li>
                ))}
              </ul>
            </div>
          </div>
        </>
      )}
    </div>
  );
}

import { useEffect, useState } from "react";
import DocumentPicker from "../components/DocumentPicker.jsx";
import DocumentViewer from "../components/DocumentViewer.jsx";
import Sidebar from "../components/Sidebar.jsx";
import { uploadDocument, compareDocuments } from "../api.js";

function getDefaultAlpha() {
  const stored = localStorage.getItem("defaultAlpha");
  return stored !== null ? parseFloat(stored) : 0.5;
}

export default function ComparePage() {
  const [fileA, setFileA] = useState(null);
  const [fileB, setFileB] = useState(null);
  const [uploadedA, setUploadedA] = useState(null);
  const [uploadedB, setUploadedB] = useState(null);
  const [alpha, setAlpha] = useState(getDefaultAlpha);
  const [result, setResult] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const [activeMatchIndex, setActiveMatchIndex] = useState(null);

  const matches = result?.semanticDetail?.topMatches ?? [];

  useEffect(() => {
    if (activeMatchIndex === null) return;
    document.getElementById(`sent-${matches[activeMatchIndex]?.sentenceAIndex}`)
      ?.scrollIntoView({ behavior: "smooth", block: "center" });
    document.getElementById(`match-${activeMatchIndex}`)
      ?.scrollIntoView({ behavior: "smooth", block: "center" });
  }, [activeMatchIndex]);

  async function handleCompare() {
    setError(null);
    setResult(null);
    setActiveMatchIndex(null);
    setBusy(true);
    try {
      const docA = uploadedA ?? (await uploadDocument(fileA));
      const docB = uploadedB ?? (await uploadDocument(fileB));
      setUploadedA(docA);
      setUploadedB(docB);

      const comparison = await compareDocuments(docA.documentId, docB.documentId, alpha);
      setResult(comparison);
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }

  function resetUpload(which, file) {
    if (which === "a") {
      setFileA(file);
      setUploadedA(null);
    } else {
      setFileB(file);
      setUploadedB(null);
    }
    setResult(null);
    setActiveMatchIndex(null);
  }

  const canCompare = (fileA || uploadedA) && (fileB || uploadedB) && !busy;

  return (
    <div className="page-container">
      <div className="toolbar">
        <div className="picker-row">
          <DocumentPicker
            label="Document A"
            file={fileA}
            uploadedDoc={uploadedA}
            onFileChange={(f) => resetUpload("a", f)}
          />
          <DocumentPicker
            label="Document B"
            file={fileB}
            uploadedDoc={uploadedB}
            onFileChange={(f) => resetUpload("b", f)}
          />
        </div>

        <div className="alpha-control">
          <label htmlFor="alpha">
            Hybrid weight α = {alpha.toFixed(2)} (1.0 = syntactic only, 0.0 = semantic only)
          </label>
          <input
            id="alpha"
            type="range"
            min="0"
            max="1"
            step="0.05"
            value={alpha}
            onChange={(e) => setAlpha(parseFloat(e.target.value))}
          />
        </div>

        <button onClick={handleCompare} disabled={!canCompare}>
          {busy ? "Comparing..." : "Compare Documents"}
        </button>

        {error && <p className="error">{error}</p>}
      </div>

      {result && (
        <div className="workspace">
          <DocumentViewer
            sentences={result.sourceSentences}
            matches={matches}
            activeMatchIndex={activeMatchIndex}
            onSelectMatch={setActiveMatchIndex}
          />
          <Sidebar
            result={result}
            matches={matches}
            activeMatchIndex={activeMatchIndex}
            onSelectMatch={setActiveMatchIndex}
          />
        </div>
      )}
    </div>
  );
}

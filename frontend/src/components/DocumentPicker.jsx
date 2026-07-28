export default function DocumentPicker({ label, file, onFileChange, uploadedDoc }) {
  return (
    <div className="document-picker">
      <label>{label}</label>
      <input
        type="file"
        accept=".txt,.pdf,.docx,.doc"
        onChange={(e) => onFileChange(e.target.files[0] ?? null)}
      />
      {file && <p className="file-name">{file.name}</p>}
      {uploadedDoc && (
        <>
          <p className="upload-status">
            Uploaded (id #{uploadedDoc.documentId}, {uploadedDoc.extractedCharacterCount} chars extracted)
          </p>
          {uploadedDoc.aiLikelihoodScore !== null && uploadedDoc.aiLikelihoodScore !== undefined && (
            <p className="upload-ai-hint">
              AI-writing likelihood (heuristic): {Math.round(uploadedDoc.aiLikelihoodScore * 100)}%
            </p>
          )}
        </>
      )}
    </div>
  );
}

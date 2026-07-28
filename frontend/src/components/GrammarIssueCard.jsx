export default function GrammarIssueCard({ issue }) {
  return (
    <div className="grammar-card">
      <div className="grammar-card-header">
        <span className="pill pill-grammar">{issue.category}</span>
      </div>
      <p className="grammar-message">{issue.shortMessage || issue.message}</p>
      <p className="grammar-context">
        &ldquo;{issue.context}&rdquo;
      </p>
      {issue.suggestions.length > 0 && (
        <div className="grammar-suggestions">
          {issue.suggestions.map((s, i) => (
            <span key={i} className="pill pill-suggestion">{s}</span>
          ))}
        </div>
      )}
    </div>
  );
}

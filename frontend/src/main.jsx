import { StrictMode, useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import 'bootstrap/dist/css/bootstrap.min.css';

const usd = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });

function App() {
  const [text, setText] = useState('');
  const [search, setSearch] = useState({ q: '', category: '', page: 0 });
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Debounce typing; a new query starts again at the first page.
  useEffect(() => {
    const timer = setTimeout(
      () => setSearch((s) => (s.q === text ? s : { ...s, q: text, page: 0 })), 300);
    return () => clearTimeout(timer);
  }, [text]);

  // Abort the previous request so a slow, stale response can never win.
  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setError('');
    fetch(`/api/products/search?${new URLSearchParams(search)}`, { signal: controller.signal })
      .then((res) => {
        if (!res.ok) throw new Error(`Search failed (HTTP ${res.status}).`);
        return res.json();
      })
      .then((data) => {
        if (controller.signal.aborted) return;
        setResult(data);
        setLoading(false);
      })
      .catch((e) => {
        if (controller.signal.aborted) return;
        setError(`${e.message} Check that the API is running, then change the search.`);
        setResult(null);
        setLoading(false);
      });
    return () => controller.abort();
  }, [search]);

  const goTo = (page) => setSearch((s) => ({ ...s, page }));

  return (
    <main className="container py-4" style={{ maxWidth: 760 }}>
      <h1 className="h3 mb-3">Product search</h1>
      <div className="row g-2 mb-3">
        <div className="col-sm-8">
          <label className="form-label" htmlFor="q">Name starts with</label>
          <input id="q" className="form-control" type="search" maxLength={80}
            value={text} onChange={(e) => setText(e.target.value)} />
        </div>
        <div className="col-sm-4">
          <label className="form-label" htmlFor="category">Category</label>
          <select id="category" className="form-select" value={search.category}
            onChange={(e) => setSearch({ q: text, category: e.target.value, page: 0 })}>
            <option value="">All categories</option>
            <option value="TOOLS">Tools</option>
            <option value="OFFICE">Office</option>
            <option value="ELECTRONICS">Electronics</option>
          </select>
        </div>
      </div>

      <div aria-live="polite">
        {loading && <p>Loading…</p>}
        {error && <div className="alert alert-danger" role="alert">{error}</div>}
        {!loading && result && <p>{result.total.toLocaleString('en-US')} products found</p>}
        {!loading && result?.total === 0 && <p>Try a shorter name or another category.</p>}
      </div>

      {result?.items.length > 0 && (
        <div className="table-responsive">
          <table className="table table-striped">
            <thead>
              <tr><th>Name</th><th>Category</th><th className="text-end">Price</th></tr>
            </thead>
            <tbody>
              {result.items.map((p) => (
                <tr key={p.id}>
                  <td>{p.name}</td>
                  <td>{p.category}</td>
                  <td className="text-end">{usd.format(p.priceCents / 100)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {result?.totalPages > 1 && (
        <nav className="d-flex justify-content-between align-items-center" aria-label="Pages">
          <button className="btn btn-outline-primary" disabled={loading || search.page === 0}
            onClick={() => goTo(search.page - 1)}>Previous</button>
          <span>Page {result.page + 1} of {result.totalPages}</span>
          <button className="btn btn-outline-primary"
            disabled={loading || search.page + 1 >= result.totalPages || search.page >= 1000}
            onClick={() => goTo(search.page + 1)}>Next</button>
        </nav>
      )}
    </main>
  );
}

createRoot(document.getElementById('root')).render(<StrictMode><App /></StrictMode>);

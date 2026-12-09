import React, { useEffect, useState } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import { discoveryIntelligenceApi } from '../services/discoveryIntelligenceApi';
import type { RelationshipGraph, ResearchPathway, ResearchPathwaySummary } from '../types/discoveryIntelligence';
import { filterGraphEdgesByType } from '../utils/discoveryIntelligenceUtils';

export const KnowledgeGraphAndPathwaysPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const [recordIdInput, setRecordIdInput] = useState(searchParams.get('recordId') || '');
  const [depth, setDepth] = useState(2);
  const [relationshipTypeFilter, setRelationshipTypeFilter] = useState('ALL');
  const [graph, setGraph] = useState<RelationshipGraph | null>(null);
  const [pathways, setPathways] = useState<ResearchPathwaySummary[]>([]);
  const [selectedPathway, setSelectedPathway] = useState<ResearchPathway | null>(null);
  const [exportMarkdown, setExportMarkdown] = useState<string | null>(null);
  const [newPathwayTitle, setNewPathwayTitle] = useState('');
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    discoveryIntelligenceApi
      .listPathways()
      .then((res) => setPathways(res.data))
      .catch(() => setPathways([]));
  }, []);

  useEffect(() => {
    const initialId = searchParams.get('recordId');
    if (initialId) {
      loadGraph(initialId, 2);
    }
  }, [searchParams]);

  async function loadGraph(id: string, requestedDepth: number) {
    if (!id.trim()) return;
    setMessage(null);
    try {
      const res = await discoveryIntelligenceApi.exploreGraph(id.trim(), { depth: requestedDepth });
      setGraph(res.data);
    } catch {
      setMessage('Unable to explore graph for this record (check UUID or access permissions).');
      setGraph(null);
    }
  }

  async function handleSavePathwayFromGraph() {
    if (!graph || graph.nodes.length === 0 || !newPathwayTitle.trim()) return;
    try {
      const created = await discoveryIntelligenceApi.createPathway({
        title: newPathwayTitle.trim(),
        rootRecordId: graph.rootRecordId,
        visibility: 'PRIVATE',
        nodes: graph.nodes.slice(0, 6).map((n, index) => ({
          archiveRecordId: n.archiveRecordId,
          stepOrder: index + 1,
          note: `Hop ${n.hopDistance}`
        }))
      });
      setSelectedPathway(created.data);
      setPathways((prev) => [
        {
          id: created.data.id,
          ownerUserId: created.data.ownerUserId,
          title: created.data.title,
          visibility: created.data.visibility,
          nodeCount: created.data.nodes.length
        },
        ...prev
      ]);
      setNewPathwayTitle('');
      setMessage('Saved research pathway from authorized graph nodes.');
    } catch {
      setMessage('Could not save research pathway.');
    }
  }

  async function handleOpenPathway(id: string) {
    const res = await discoveryIntelligenceApi.getPathway(id);
    setSelectedPathway(res.data);
    setExportMarkdown(null);
  }

  async function handleExportMarkdown(id: string) {
    const res = await discoveryIntelligenceApi.exportPathwayMarkdown(id);
    setExportMarkdown(res.data);
  }

  const filteredEdges = graph ? filterGraphEdgesByType(graph.edges, relationshipTypeFilter) : [];

  return (
    <div className="min-h-screen bg-slate-50 py-8">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Knowledge Graph & Research Pathways</h1>
            <p className="text-sm text-slate-600">Explore approved, evidence-backed connections across archives.</p>
          </div>
          <Link to="/discover" className="text-sm text-indigo-700 hover:underline">
            ← Back to Discovery Home
          </Link>
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            loadGraph(recordIdInput, depth);
          }}
          className="bg-white p-4 rounded-xl border border-slate-200 flex flex-wrap items-center gap-3"
        >
          <input
            type="text"
            value={recordIdInput}
            onChange={(e) => setRecordIdInput(e.target.value)}
            placeholder="Archive Record UUID..."
            className="flex-1 min-w-[260px] px-3 py-2 border border-slate-300 rounded-md text-sm font-mono"
          />
          <select
            value={depth}
            onChange={(e) => setDepth(Number(e.target.value))}
            className="px-3 py-2 border border-slate-300 rounded-md text-sm"
          >
            <option value={1}>Depth 1</option>
            <option value={2}>Depth 2</option>
            <option value={3}>Depth 3 (Max)</option>
          </select>
          <button type="submit" className="px-4 py-2 bg-indigo-600 text-white text-sm rounded-md font-medium">
            Explore Graph
          </button>
        </form>

        {message && <div className="p-3 bg-blue-50 text-blue-800 rounded-md text-sm">{message}</div>}

        {graph && (
          <section className="bg-white p-5 rounded-xl border border-slate-200 space-y-4">
            <div className="p-3 rounded bg-amber-50 text-amber-900 text-xs">
              {graph.provenancePolicyNote}
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="text-base font-semibold">
                Authorized Nodes ({graph.nodes.length}) & Edges ({filteredEdges.length})
              </h2>
              <div className="flex items-center gap-2">
                <input
                  type="text"
                  value={newPathwayTitle}
                  onChange={(e) => setNewPathwayTitle(e.target.value)}
                  placeholder="New pathway title..."
                  className="px-2.5 py-1 border border-slate-300 rounded text-xs"
                />
                <button
                  type="button"
                  onClick={handleSavePathwayFromGraph}
                  className="px-3 py-1 bg-emerald-600 text-white rounded text-xs font-medium"
                >
                  Save as Research Pathway
                </button>
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <h3 className="text-xs font-semibold uppercase text-slate-500 mb-2">Connected Heritage Records</h3>
                <ul className="space-y-2">
                  {graph.nodes.map((node) => (
                    <li key={node.nodeId} className="p-2.5 border border-slate-200 rounded-lg text-sm">
                      <div className="font-medium text-slate-900">{node.label}</div>
                      <div className="text-xs text-slate-500">
                        Hop {node.hopDistance} · {node.originalLanguage || 'unknown'} · {node.region || 'unspecified region'}
                      </div>
                    </li>
                  ))}
                </ul>
              </div>
              <div>
                <div className="flex items-center justify-between mb-2">
                  <h3 className="text-xs font-semibold uppercase text-slate-500">Evidence-Backed Edges</h3>
                  <select
                    value={relationshipTypeFilter}
                    onChange={(e) => setRelationshipTypeFilter(e.target.value)}
                    className="text-xs border border-slate-300 rounded px-2 py-1"
                  >
                    <option value="ALL">All types</option>
                    <option value="ASSOCIATED_WITH">ASSOCIATED_WITH</option>
                    <option value="USES_INSTRUMENT">USES_INSTRUMENT</option>
                    <option value="INFLUENCED_BY">INFLUENCED_BY</option>
                    <option value="CONTEMPORARY_VARIANT_OF">CONTEMPORARY_VARIANT_OF</option>
                  </select>
                </div>
                <ul className="space-y-2">
                  {filteredEdges.map((edge) => (
                    <li key={edge.relationshipId} className="p-2.5 border border-slate-200 rounded-lg text-xs">
                      <div className="font-semibold text-indigo-700">{edge.relationshipType} ({edge.status})</div>
                      <p className="text-slate-700 mt-1">{edge.description || edge.provenanceNote}</p>
                      <p className="text-slate-500 mt-1">Evidence citations: {edge.evidence.length}</p>
                    </li>
                  ))}
                </ul>
              </div>
            </div>
          </section>
        )}

        <section className="bg-white p-5 rounded-xl border border-slate-200 space-y-3">
          <h2 className="text-lg font-semibold text-slate-900">Saved Research Pathways</h2>
          {pathways.length === 0 ? (
            <p className="text-sm text-slate-500">No visible saved research pathways yet.</p>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              {pathways.map((pw) => (
                <div key={pw.id} className="p-3 border border-slate-200 rounded-lg flex items-center justify-between">
                  <div>
                    <div className="font-medium text-slate-900">{pw.title}</div>
                    <div className="text-xs text-slate-500">{pw.visibility} · {pw.nodeCount} steps</div>
                  </div>
                  <div className="flex gap-2">
                    <button
                      type="button"
                      onClick={() => handleOpenPathway(pw.id)}
                      className="text-xs px-2.5 py-1 border border-slate-300 rounded"
                    >
                      Open
                    </button>
                    <button
                      type="button"
                      onClick={() => handleExportMarkdown(pw.id)}
                      className="text-xs px-2.5 py-1 bg-slate-800 text-white rounded"
                    >
                      Export MD
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}

          {selectedPathway && (
            <div className="mt-4 p-4 bg-slate-50 rounded-lg border border-slate-200">
              <h3 className="font-semibold text-slate-900">{selectedPathway.title}</h3>
              <ol className="mt-2 space-y-1 text-sm list-decimal list-inside">
                {selectedPathway.nodes.map((node) => (
                  <li key={node.id}>
                    {node.title} ({node.originalLanguage || 'unknown'}) {node.note ? `— ${node.note}` : ''}
                  </li>
                ))}
              </ol>
            </div>
          )}

          {exportMarkdown && (
            <pre className="mt-3 p-3 bg-slate-900 text-slate-100 rounded text-xs overflow-auto">{exportMarkdown}</pre>
          )}
        </section>
      </div>
    </div>
  );
};

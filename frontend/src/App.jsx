import { NavLink, Route, Routes } from 'react-router-dom';
import { Activity, Boxes, FilePlus2 } from 'lucide-react';
import TemplateBuilder from './pages/TemplateBuilder.jsx';
import TemplateList from './pages/TemplateList.jsx';
import SimulationMonitor from './pages/SimulationMonitor.jsx';

export default function App() {
  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">AsyncSim</div>
        <nav>
          <NavLink to="/" end><Boxes size={18} /> Templates</NavLink>
          <NavLink to="/templates/new"><FilePlus2 size={18} /> Builder</NavLink>
          <NavLink to="/runs"><Activity size={18} /> Monitor</NavLink>
        </nav>
      </aside>
      <main className="main">
        <Routes>
          <Route path="/" element={<TemplateList />} />
          <Route path="/templates/new" element={<TemplateBuilder />} />
          <Route path="/templates/:id/edit" element={<TemplateBuilder />} />
          <Route path="/runs" element={<SimulationMonitor />} />
        </Routes>
      </main>
    </div>
  );
}

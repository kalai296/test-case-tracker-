import { Route, Routes } from "react-router-dom";
import CpxHome from "./CpxHome";
import PatientCheckIn from "./PatientCheckIn";
import StaffDashboard from "./StaffDashboard";

export default function CpxApp() {
  return (
    <Routes>
      <Route path="/" element={<CpxHome />} />
      <Route path="/check-in/:sessionId" element={<PatientCheckIn />} />
      <Route path="/staff" element={<StaffDashboard />} />
    </Routes>
  );
}
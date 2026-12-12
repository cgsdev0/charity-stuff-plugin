import { useEffect } from "react";
import { useStore } from "./store";

const rewriteHostname = () => {
  let portString = "";
  if (window.location.port !== "80") {
    portString = `:${window.location.port}`;
  }
  if (window.location.port === "5173") {
    portString = `:3009`;
  }
  return window.location.hostname + portString;
};

export const useData = (env: "production" | "auto") => {
  const { set } = useStore();
  useEffect(() => {
    console.log(set);
  }, []);
};

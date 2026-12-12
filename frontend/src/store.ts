import { create } from "zustand";
import { produce } from "immer";
import { combine } from "zustand/middleware";

export interface Stream {
  user_id: string;
  user_login: string;
  display_name: string;
  profile_image_url: string;
}

export interface Data {
  online: Stream[];
  offline: Stream[];
}

type DataStore = {
  data: Data;
};

let timer: ReturnType<typeof setInterval>;

export const useStore = create<DataStore>(combine(
  {online: [], offline: []},
  (set) => {
  const fetchData = async () => {
      const res = await fetch(`https://event.badcop.games/api/streams`);
      const data = await res.json() as Data;
      console.log(data);
      set({ ...data });
  };

  fetchData();
  setInterval(fetchData, 1000 * 60);
}));

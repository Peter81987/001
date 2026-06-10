package com.neuedu.hisweb.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.neuedu.hisweb.entity.Announcement;
import com.neuedu.hisweb.mapper.AnnouncementMapper;
import com.neuedu.hisweb.service.IAnnouncementService;
import org.springframework.stereotype.Service;

@Service
public class AnnouncementServiceImpl
        extends ServiceImpl<AnnouncementMapper, Announcement>
        implements IAnnouncementService {

}
